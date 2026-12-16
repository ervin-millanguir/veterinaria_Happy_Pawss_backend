"""Prueba aislada: dos Spring reales y dos bases en un PostgreSQL temporal.

No lee .env ni se conecta a RDS. El clúster se crea en una carpeta nueva y sólo
escucha en 127.0.0.1. Usa --frontend para comprobar también el flujo en Chromium.
"""
import argparse
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--pg-bin', type=Path, required=True)
parser.add_argument('--frontend', type=Path)
parser.add_argument('--skip-build', action='store_true')
parser.add_argument('--contract', action='store_true', help='Ejecutar además la suite REST principal actualizada')
parser.add_argument('--maven', default='mvn')
args = parser.parse_args()

def free_port():
    with socket.socket() as s:
        s.bind(('127.0.0.1', 0))
        return s.getsockname()[1]

# urllib no debe enviar sesiones ni tráfico de pruebas a un proxy externo.
local_http = urllib.request.build_opener(urllib.request.ProxyHandler({}))
pg_port, main_port, clinic_port, vite_port = free_port(), free_port(), free_port(), free_port()
base = f'http://127.0.0.1:{main_port}/api/v1'
clinic = f'http://127.0.0.1:{clinic_port}/api/v1/clinica'
processes = []
passed = 0

def check(name, actual, expected):
    global passed
    assert actual == expected, f'{name}: esperado {expected}, recibido {actual}'
    passed += 1
    print(f'OK {passed} - {name}', flush=True)

def request(url, method='GET', data=None, token=None):
    headers = {'Content-Type': 'application/json'}
    if token:
        headers['Authorization'] = f'Bearer {token}'
    req = urllib.request.Request(url, method=method, headers=headers,
        data=None if data is None else json.dumps(data).encode())
    try:
        response = local_http.open(req, timeout=12)
    except urllib.error.HTTPError as error:
        response = error
    raw = response.read()
    return response.status, json.loads(raw) if raw else None

def wait(url, process):
    deadline = time.monotonic() + 60
    while time.monotonic() < deadline:
        if process.poll() is not None:
            raise RuntimeError('Un servicio no pudo arrancar; revisar sus logs locales.')
        try:
            with local_http.open(url, timeout=2) as response:
                if response.status == 200:
                    return
        except (OSError, ValueError):
            pass
        time.sleep(.25)
    raise TimeoutError('El servicio de pruebas no respondió.')

with tempfile.TemporaryDirectory(prefix='happy-eft-') as temporary:
    temp = Path(temporary)
    logs = []
    pg_started = False
    # Eliminar overrides heredados que pudieran redirigir servicios/bases.
    env = {k: v for k, v in os.environ.items() if not k.startswith(('SPRING_', 'SERVER_', 'HP_', 'CLINIC_', 'DB_', 'PG')) and k not in ('JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS')}
    env.update(PGHOST='127.0.0.1', PGPORT=str(pg_port), PGUSER='happy_eft', PGDATABASE='postgres')

    def sql(query, database='happy_paws_eft_test'):
        result = subprocess.run([str(args.pg_bin / 'psql'), '-X', '-v', 'ON_ERROR_STOP=1', '-At', '-d', database],
            input=query, text=True, env=env, capture_output=True, check=True)
        return result.stdout.strip()

    def start(command, directory, variables, name):
        log = open(temp / f'{name}.log', 'w+')
        logs.append((name, log))
        process = subprocess.Popen(command, cwd=directory, env=variables, stdout=log, stderr=subprocess.STDOUT)
        processes.append(process)
        return process

    try:
        if not args.skip_build:
            for module in ('springboot', 'clinica'):
                subprocess.run([args.maven, '-B', 'package'], cwd=ROOT / 'backend' / module, check=True, env=env)
        subprocess.run([str(args.pg_bin / 'initdb'), '-D', str(temp / 'pg'), '-U', 'happy_eft', '--auth=trust', '--no-locale', '--encoding=UTF8'], check=True, capture_output=True, env=env)
        subprocess.run([str(args.pg_bin / 'pg_ctl'), '-D', str(temp / 'pg'), '-l', str(temp / 'pg.log'), '-o', f"-h 127.0.0.1 -p {pg_port} -k ''", 'start'], check=True, capture_output=True, env=env)
        pg_started = True
        sql('CREATE DATABASE happy_paws_eft_test; CREATE DATABASE happy_paws_clinica_eft_test;', 'postgres')
        database = ROOT / 'backend/nodejs/database'
        for filename in ('auth.sql', 'usuarios_roles.sql', 'schema.sql', 'citas.sql'):
            sql((database / filename).read_text())
        # Registro anterior a la migración: no se debe asociar por nombre.
        sql("INSERT INTO usuarios(nombre,apellido,correo,contrasena_hash,rol_id) VALUES('Anterior','Ficticio','anterior@example.test','no-utilizable',(SELECT id FROM roles WHERE nombre='CLIENTE')); INSERT INTO servicios(nombre,precio) VALUES('Servicio anterior',1000); INSERT INTO citas(usuario_id,servicio_id,nombre_mascota,especie,fecha,hora,motivo,estado) VALUES(1,1,'Mascota anterior','Perro','2020-01-01','08:00','Historial ficticio','Atendida');")
        migration = (database / 'mascota_cita_eft.sql').read_text()
        sql(migration); sql(migration)
        sql((database / 'contactos_eft.sql').read_text())
        sql((database / 'contactos_eft.sql').read_text())
        check('migración repetible conserva cita histórica sin atribuir mascota', sql("SELECT nombre_mascota || ':' || (mascota_id IS NULL)::text FROM citas WHERE id=1"), 'Mascota anterior:true')
        sql("UPDATE servicios SET categoria='Consulta' WHERE id=1")
        category_migration=(database / 'categorias_eft.sql').read_text()
        sql(category_migration); sql(category_migration)
        check('categorías migran texto histórico sin duplicar',sql("SELECT count(*) FROM categorias WHERE tipo='servicios' AND nombre='Consulta'"),'1')
        check('categoría histórica queda asociada por ID',sql("SELECT (categoria_id IS NOT NULL)::text FROM servicios WHERE id=1"),'true')
        secret = secrets.token_urlsafe(48)
        common = {**env, 'DB_USER': 'happy_eft', 'DB_PASSWORD': '', 'JWT_SECRET': secret,
            'HP_JDBC_URL': f'jdbc:postgresql://127.0.0.1:{pg_port}/happy_paws_eft_test',
            'HP_PORT': str(main_port), 'HP_CLINIC_URL': f'http://127.0.0.1:{clinic_port}',
            'CORS_ORIGINS': f'http://127.0.0.1:{vite_port}'}
        main = start(['java', '-jar', 'target/backend-0.0.1-SNAPSHOT.jar'], ROOT / 'backend/springboot', common, 'principal')
        clinical_env = {**env, 'CLINIC_DB_USER': 'happy_eft', 'CLINIC_DB_PASSWORD': '',
            'CLINIC_JDBC_URL': f'jdbc:postgresql://127.0.0.1:{pg_port}/happy_paws_clinica_eft_test',
            'CLINIC_PORT': str(clinic_port), 'CLINIC_IDENTITY_URL': f'http://127.0.0.1:{main_port}'}
        clinical = start(['java', '-jar', 'target/clinica-1.0.0.jar'], ROOT / 'backend/clinica', clinical_env, 'clinico')
        wait(base + '/health', main); wait(clinic + '/health', clinical)
        accounts = {}
        for role in ('owner', 'other', 'staff', 'admin'):
            correo = f'{role}-{secrets.token_hex(4)}@example.test'
            password = 'Prueba-ficticia-' + secrets.token_hex(8)
            status, profile = request(base + '/auth/registro', 'POST', {'nombre': 'Prueba', 'apellido': role, 'correo': correo, 'contrasena': password})
            check(f'registro ficticio {role}', status, 201)
            user_id = profile['usuario']['id']
            if role in ('staff', 'admin'):
                target = 'recepcionista' if role == 'staff' else 'administrador'
                sql(f"UPDATE usuarios SET rol_id=(SELECT id FROM roles WHERE nombre='{target}') WHERE id={user_id}")
            status, login = request(base + '/auth/login', 'POST', {'correo': correo, 'contrasena': password})
            check(f'ingreso {role}', status, 200)
            accounts[role] = {'correo': correo, 'contrasena': password, 'token': login['token'], 'id': user_id}
        owner, other, staff, admin = (accounts[k]['token'] for k in ('owner', 'other', 'staff', 'admin'))
        check('categorías públicas sin sesión',request(base+'/categorias')[0],200)
        check('alias público de categorías',request(base.replace('/api/v1','/api')+'/categorias')[0],200)
        check('tipo de categoría inválido',request(base+'/categorias?tipo=inexistente')[0],400)
        cat_body={'nombre':'Control categorías EFT','tipo':'servicios'}
        check('crear categoría sin sesión',request(base+'/categorias','POST',cat_body)[0],401)
        for token in (owner,staff):
            check('rol no administrador no crea categorías',request(base+'/categorias','POST',cat_body,token)[0],403)
        status,cat=request(base+'/categorias','POST',cat_body,admin)
        check('administrador crea categoría',status,201)
        cat_id=cat['id']
        check('nombre repetido ignora mayúsculas y bordes',request(base+'/categorias','POST',{'nombre':'  CONTROL CATEGORÍAS EFT  ','tipo':'servicios'},admin)[0],409)
        status,product_cat=request(base+'/categorias','POST',{'nombre':cat_body['nombre'],'tipo':'productos'},admin)
        check('mismo nombre permitido para otro tipo',status,201)
        status,category_product=request(base+'/productos','POST',{'nombre':'Producto categoría EFT','precio':1500,'stock':2,'categoriaId':product_cat['id']},admin)
        check('producto queda asociado a categoría',status,201)
        check('renombra categoría de productos',request(base+f"/categorias/{product_cat['id']}",'PUT',{'nombre':'Productos renombrados EFT'},admin)[0],200)
        check('producto público refleja renombrado',request(base+f"/productos/{category_product['id']}")[1]['categoria'],'Productos renombrados EFT')
        check('categoría de productos asociada no se elimina',request(base+f"/categorias/{product_cat['id']}",'DELETE',token=admin)[0],409)
        check('categoría vacía inválida',request(base+'/categorias','POST',{'nombre':'  ','tipo':'servicios'},admin)[0],400)
        check('tipo de categoría inválido al crear',request(base+'/categorias','POST',{'nombre':'Otro','tipo':'otro'},admin)[0],400)
        item_body={'nombre':'Servicio categorizado EFT','descripcion':'Control ficticio','precio':1000,'categoriaId':cat_id}
        status,item=request(base+'/servicios','POST',item_body,admin)
        check('servicio queda asociado a categoría',status,201)
        check('API devuelve ID estable de categoría',item['categoriaId'],cat_id)
        check('rechaza categoría del tipo incorrecto',request(base+f"/servicios/{item['id']}",'PUT',{'categoriaId':product_cat['id']},admin)[0],400)
        check('rechaza categoría inexistente',request(base+f"/servicios/{item['id']}",'PUT',{'categoriaId':2147483647},admin)[0],400)
        check('categoría asignada no se elimina',request(base+f'/categorias/{cat_id}','DELETE',token=admin)[0],409)
        check('dueño no renombra categorías',request(base+f'/categorias/{cat_id}','PUT',{'nombre':'Intruso'},owner)[0],403)
        check('recepción no elimina categorías',request(base+f'/categorias/{cat_id}','DELETE',token=staff)[0],403)
        check('tipo de categoría no se cambia',request(base+f'/categorias/{cat_id}','PUT',{'nombre':'Control','tipo':'productos'},admin)[0],400)
        renamed='Control categorías renombrado EFT'
        check('renombra categoría asignada',request(base+f'/categorias/{cat_id}','PUT',{'nombre':renamed},admin)[0],200)
        check('catálogo público refleja renombrado',request(base+f"/servicios/{item['id']}")[1]['categoria'],renamed)
        check('conteo de elementos asignados',request(base+f'/categorias/{cat_id}')[1]['asignados'],1)
        check('desasociar conserva servicio',request(base+f"/servicios/{item['id']}",'PUT',{'categoriaId':None},admin)[0],200)
        check('categoría vacía se elimina',request(base+f'/categorias/{cat_id}','DELETE',token=admin)[0],200)
        check('categoría eliminada devuelve 404',request(base+f'/categorias/{cat_id}')[0],404)
        request(base+f"/servicios/{item['id']}",'DELETE',token=admin)
        request(base+f"/productos/{category_product['id']}",'DELETE',token=admin)
        request(base+f"/categorias/{product_cat['id']}",'DELETE',token=admin)
        # Categorías existentes para verificar compatibilidad con los contratos anteriores.
        for name,kind in [('Prueba','productos'),('Nueva','productos'),('Consultas','servicios')]:
            request(base+'/categorias','POST',{'nombre':name,'tipo':kind},admin)
        pet_body = {'nombre': 'Luna EFT', 'especie': 'Gato', 'raza': ''}
        check('sin JWT no registra mascota', request(clinic + '/mis-mascotas', 'POST', pet_body)[0], 401)
        check('rechaza atribuir mascota a otro dueño', request(clinic + '/mis-mascotas', 'POST', {**pet_body, 'duenoId': accounts['other']['id']}, owner)[0], 400)
        status, pet = request(clinic + '/mis-mascotas', 'POST', pet_body, owner)
        check('dueño registra mascota', status, 201)
        check('dueño deriva de sesión', pet['duenoId'], accounts['owner']['id'])
        pet_id = pet['id']
        check('otro dueño no consulta mascota', request(clinic + f'/mascotas/{pet_id}', token=other)[0], 404)
        check('otro dueño no lista mascotas ajenas', request(clinic + '/mascotas', token=other)[1], [])
        check('cliente no edita ficha clínica', request(clinic + f'/mascotas/{pet_id}', 'PUT', pet_body, owner)[0], 403)
        status, service = request(base + '/servicios', 'POST', {'nombre': 'Control EFT', 'descripcion': 'Servicio ficticio', 'precio': 15000}, admin)
        check('administrador crea servicio', status, 201)
        status, product = request(base + '/productos', 'POST', {'nombre': 'Producto EFT', 'precio': 5000, 'stock': 10}, admin)
        check('administrador crea producto de catálogo', status, 201)
        check('detalle de producto público', request(base + f"/productos/{product['id']}")[0], 200)
        appointment = {'mascotaId': pet_id, 'servicioId': service['id'], 'fecha': '2099-01-20', 'hora': '10:30', 'motivo': 'Control ficticio', 'nombreMascota': 'Nombre adulterado', 'especie': 'Perro'}
        check('otro dueño no reserva mascota ajena', request(base + '/citas', 'POST', appointment, other)[0], 404)
        check('cita nueva requiere mascota registrada', request(base + '/citas', 'POST', {k: v for k, v in appointment.items() if k != 'mascotaId'}, owner)[0], 400)
        status, booked = request(base + '/citas', 'POST', appointment, owner)
        check('dueño solicita cita', status, 201)
        check('nombre resuelto por servidor', booked['nombreMascota'], pet_body['nombre'])
        check('especie resuelta por servidor', booked['especie'], pet_body['especie'])
        check('referencia de mascota persiste', booked['mascotaId'], pet_id)
        check('horario ocupado se rechaza', request(base + '/citas', 'POST', appointment, owner)[0], 409)
        check('rechazo no duplica la cita', sql(f"SELECT count(*) FROM citas WHERE mascota_id={pet_id}"), '1')
        receipt = base + f"/citas/{booked['id']}"
        check('dueño no cambia estado', request(receipt + '/estado', 'PATCH', {'estado': 'Confirmada'}, owner)[0], 403)
        check('recepción confirma', request(receipt + '/estado', 'PATCH', {'estado': 'Confirmada'}, staff)[0], 200)
        check('dueño consulta confirmación', request(receipt, token=owner)[1]['estado'], 'Confirmada')
        check('recepción reagenda', request(receipt + '/horario', 'PATCH', {'fecha': '2099-01-21', 'hora': '11:30'}, staff)[0], 200)
        check('dueño consulta nuevo horario', request(receipt, token=owner)[1]['fecha'], '2099-01-21')
        check('otra cuenta no consulta comprobante', request(receipt, token=other)[0], 403)
        check('recepción no administra usuarios', request(base + '/usuarios', token=staff)[0], 403)
        visit = {'fecha': '2020-01-01', 'diagnostico': 'Consulta ficticia', 'medicamentos': '', 'vacuna': 'Vacuna ficticia', 'proximaVacuna': '2020-02-01'}
        check('dueño no registra diagnósticos', request(clinic + f'/mascotas/{pet_id}/consultas', 'POST', visit, owner)[0], 403)
        check('personal registra consulta', request(clinic + f'/mascotas/{pet_id}/consultas', 'POST', visit, staff)[0], 201)
        check('historial del dueño incluye consulta', len(request(clinic + f'/mascotas/{pet_id}/consultas', token=owner)[1]), 1)
        check('otro dueño no consulta historial', request(clinic + f'/mascotas/{pet_id}/consultas', token=other)[0], 404)
        check('avisos de vacuna sólo para dueño', len(request(clinic + '/avisos', token=owner)[1]), 1)
        check('catálogo de servicios público', request(base + '/servicios')[0], 200)
        check('detalle de servicio público', request(base + f"/servicios/{service['id']}")[0], 200)
        check('catálogo de productos público', request(base + '/productos')[0], 200)
        check('visitante no modifica catálogo', request(base + '/servicios', 'POST', {'nombre': 'Inyección', 'precio': 1})[0], 401)
        contact = {'nombre': 'Consulta ficticia', 'correo': 'consulta@example.test', 'mensaje': 'Mensaje ficticio de integración pública'}
        status, saved_contact = request(base + '/contactos', 'POST', contact)
        check('visitante registra consulta real', status, 201)
        check('respuesta de contacto no expone correo', 'correo' in saved_contact, False)
        check('consulta persistida', sql(f"SELECT count(*) FROM contactos WHERE id={saved_contact['id']}"), '1')
        check('validación del contacto en servidor', request(base + '/contactos', 'POST', {**contact, 'correo': 'inválido'})[0], 400)
        check('visitante no lee contactos', request(base + '/contactos')[0], 401)
        check('dueño no lee contactos', request(base + '/contactos', token=owner)[0], 403)
        check('recepción no lee contactos', request(base + '/contactos', token=staff)[0], 403)
        check('administrador consulta contactos', request(base + '/contactos', token=admin)[1][0]['id'], saved_contact['id'])
        fixture = temp / 'fixture.json'
        fixture.write_text(json.dumps({'accounts': accounts, 'serviceId': service['id'], 'petId': pet_id}))
        fixture.chmod(0o600)
        if args.frontend:
            frontend = args.frontend.resolve()
            # Vite sólo en loopback; rutas hacia los dos servicios de pruebas.
            ui_env = {**env, 'HAPPY_TEST_MAIN_URL': f'http://127.0.0.1:{main_port}', 'HAPPY_TEST_CLINIC_URL': f'http://127.0.0.1:{clinic_port}'}
            vite = start(['npm', 'run', 'dev', '--', '--host', '127.0.0.1', '--port', str(vite_port), '--strictPort'], frontend, ui_env, 'frontend')
            wait(f'http://127.0.0.1:{vite_port}/', vite)
            subprocess.run(['node', 'scripts/mascotas-citas.e2e.cjs'], cwd=frontend,
                env={**ui_env, 'HAPPY_TEST_FIXTURE': str(fixture), 'HAPPY_TEST_BASE_URL': f'http://127.0.0.1:{vite_port}',
                     **({'HAPPY_PLAYWRIGHT_MODULE': os.environ['HAPPY_PLAYWRIGHT_MODULE']} if 'HAPPY_PLAYWRIGHT_MODULE' in os.environ else {})}, check=True)
        # Una caída clínica no puede producir una cita no comprobada.
        clinical.terminate(); clinical.wait(timeout=20)
        check('clínica caída impide reservar', request(base + '/citas', 'POST', {**appointment, 'hora': '15:00'}, owner)[0], 503)
        check('sin nuevas citas tras caída', sql(f"SELECT count(*) FROM citas WHERE mascota_id={pet_id}"), '1')
        # Reinicio real de ambos procesos, conservando sus bases temporales.
        main.terminate(); main.wait(timeout=20)
        main = start(['java', '-jar', 'target/backend-0.0.1-SNAPSHOT.jar'], ROOT / 'backend/springboot', common, 'principal-reinicio')
        clinical = start(['java', '-jar', 'target/clinica-1.0.0.jar'], ROOT / 'backend/clinica', clinical_env, 'clinico-reinicio')
        wait(base + '/health', main); wait(clinic + '/health', clinical)
        check('comprobante persiste al reiniciar', request(receipt, token=owner)[1]['fecha'], '2099-01-21')
        check('mascota persiste al reiniciar', request(clinic + f'/mascotas/{pet_id}', token=owner)[1]['nombre'], pet_body['nombre'])
        check('contacto persiste al reiniciar', request(base + '/contactos', token=admin)[1][-1]['id'], saved_contact['id'])
        for _ in range(5):
            check('validación rechaza contacto inválido', request(base + '/contactos', 'POST', {'nombre': 'x'})[0], 400)
        check('límite de envíos de contacto', request(base + '/contactos', 'POST', contact)[0], 429)
        if args.contract:
            contract_env = {**env, 'DB_HOST': '127.0.0.1', 'DB_PORT': str(pg_port),
                'DB_NAME': 'happy_paws_eft_test', 'DB_USER': 'happy_eft', 'DB_PASSWORD': '',
                'DB_SSL': 'false', 'JWT_SECRET': secret, 'HP_SPRING_CONTRACT': 'isolated-java',
                'HP_CONTRACT_BASE_URL': f'http://127.0.0.1:{main_port}',
                'HP_CONTRACT_CLINIC_URL': f'http://127.0.0.1:{clinic_port}'}
            subprocess.run(['node', '--test', 'scripts/contract.test.cjs'], cwd=ROOT / 'backend/springboot', env=contract_env, check=True)
        print(f'TOTAL API/MIGRACIÓN: {passed} comprobaciones aprobadas', flush=True)
    except Exception:
        for name, log in logs:
            log.flush(); log.seek(0)
            # Logs de los servicios no incluyen las credenciales ficticias.
            print(f'LOG {name}:\n' + log.read()[-4000:])
        raise
    finally:
        for process in reversed(processes):
            if process.poll() is None:
                process.terminate()
                try: process.wait(timeout=20)
                except subprocess.TimeoutExpired: process.kill(); process.wait()
        for _, log in logs: log.close()
        if pg_started:
            subprocess.run([str(args.pg_bin / 'pg_ctl'), '-D', str(temp / 'pg'), 'stop', '-m', 'fast'], env=env, capture_output=True)
