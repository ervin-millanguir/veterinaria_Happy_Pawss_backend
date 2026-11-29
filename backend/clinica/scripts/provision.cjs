// Execute with Node 22 from an existing nodejs directory with pg installed.
const {createRequire}=require('node:module');const {resolve,dirname}=require('node:path');
const {readFileSync,writeFileSync,existsSync}=require('node:fs');const {randomBytes}=require('node:crypto');
const {Client}=createRequire(resolve(process.cwd(),'package.json'))('pg');
const {DB_HOST:host,DB_NAME:db,DB_PORT:port='5432',DB_USER:user,DB_PASSWORD:password,DB_CA_PATH:ca,DB_SSL:ssl}=process.env;
const out=process.argv[2];const target='happy_paws_clinica';const role='happy_paws_clinica_app';
if(!out||existsSync(out)||!host?.endsWith('.rds.amazonaws.com')||db!=='happy_paws'||ssl!=='true'||!ca||!user||!password)throw Error('Se necesita RDS existente y una ruta de salida nueva, fuera del repo');
const secret=randomBytes(32).toString('hex');const cert=resolve(ca);const client=new Client({host,port:Number(port),database:db,user,password,ssl:{ca:readFileSync(cert,'utf8'),rejectUnauthorized:true}});
(async()=>{await client.connect();try{
 if((await client.query('SELECT 1 FROM pg_database WHERE datname=$1',[target])).rowCount||(await client.query('SELECT 1 FROM pg_roles WHERE rolname=$1',[role])).rowCount)throw Error('Base o rol ya existen; no se modifican');
 await client.query(`CREATE ROLE ${role} LOGIN PASSWORD '${secret}'`);
 try{await client.query(`GRANT ${role} TO CURRENT_USER`);await client.query(`CREATE DATABASE ${target} OWNER ${role}`);}catch(e){await client.query(`DROP ROLE ${role}`);throw e;}
 await client.query(`REVOKE CONNECT ON DATABASE ${target} FROM PUBLIC`);
 writeFileSync(out,`CLINIC_JDBC_URL=jdbc:postgresql://${host}:${port}/${target}?sslmode=verify-full&sslrootcert=/run/rds-ca.pem\nCLINIC_DB_USER=${role}\nCLINIC_DB_PASSWORD=${secret}\nCLINIC_PORT=8082\nCLINIC_IDENTITY_URL=http://127.0.0.1:8081\n`,{mode:0o600,flag:'wx'});
 console.log('Base clínica independiente creada; configuración guardada sin mostrar contraseña.');
 }finally{await client.end();}})().catch(e=>{console.error('No se completó la creación: '+(e.code||e.message));process.exitCode=1;});
