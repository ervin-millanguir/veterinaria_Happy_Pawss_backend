package cl.duoc.backend.service;
import cl.duoc.backend.repository.Store;
import cl.duoc.backend.exception.ApiError;
import cl.duoc.backend.security.*;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.dao.DuplicateKeyException;
import java.util.*;
import static cl.duoc.backend.service.Validation.*;
@Service
public class UserService {
    private final Store db; private final BCryptPasswordEncoder bcrypt; private final Tokens tokens;
    public UserService(Store db,BCryptPasswordEncoder bcrypt,Tokens tokens){this.db=db;this.bcrypt=bcrypt;this.tokens=tokens;}
    public List<Map<String,Object>> list(){return db.list(Store.USER+" ORDER BY u.id");}
    public Map<String,Object> get(int id){var u=db.user(id);if(u==null)throw ApiError.missing("Usuario no encontrado");return u;}
    private int roleId(String role){var r=db.one("SELECT id FROM roles WHERE LOWER(nombre)=LOWER(?)",role);if(r==null)throw ApiError.bad("Rol inexistente");return Store.id(r);}
    public Map<String,Object> create(Map<String,Object>b,String role){
        String nombre=text(b,"nombre",2,120), apellido=text(b,"apellido",2,120), correo=email(b), rut=optional(b,"rut","[0-9]{7,8}-[0-9K]"),tel=optional(b,"telefono","\\+?[0-9]{8,15}"),pass=password(b,false);int rid=roleId(role);
        if(db.one("SELECT id FROM usuarios WHERE LOWER(correo)=LOWER(?)",correo)!=null)throw ApiError.conflict("El correo ya está registrado");
        if(rut!=null&&db.one("SELECT id FROM usuarios WHERE rut=?",rut)!=null)throw ApiError.conflict("El RUT ya está registrado");
        String hash=bcrypt.encode(pass);try{return get(Store.id(db.one("INSERT INTO usuarios(nombre,apellido,rut,correo,telefono,contrasena_hash,contrasena,rol_id) VALUES(?,?,?,?,?,?,?,?) RETURNING id",nombre,apellido,rut,correo,tel,hash,hash,rid)));}catch(DuplicateKeyException e){throw ApiError.conflict("El correo o RUT ya está registrado");}
    }
    public Map<String,Object> login(Map<String,Object>b){String correo=email(b),p=password(b,true); var u=db.one("SELECT u.id,COALESCE(u.contrasena_hash,u.contrasena) AS hash,u.activo FROM usuarios u WHERE LOWER(u.correo)=LOWER(?)",correo);if(u==null||!Boolean.TRUE.equals(u.get("activo"))||!(u.get("hash") instanceof String h)||!bcrypt.matches(p,h))throw new ApiError(401,"Credenciales incorrectas");var user=get(Store.id(u));var profile=new LinkedHashMap<>(user);profile.remove("fecha_registro");profile.remove("creado_en");return Map.of("mensaje","Inicio de sesión exitoso","token",tokens.issue(Store.id(user),String.valueOf(user.get("rol"))),"tipo","Bearer","usuario",profile);}
    public Map<String,Object> edit(int id,Map<String,Object>b,int actor,boolean admin){
        if(!admin&&actor!=id)throw ApiError.forbidden("Solo puedes editar tu cuenta");if(!admin&&(b.containsKey("rol")||b.containsKey("activo")))throw ApiError.forbidden("Solo el administrador cambia rol o estado");
        Map<String,Object> changes=new LinkedHashMap<>();for(String k:List.of("nombre","apellido"))if(b.containsKey(k))changes.put(k,text(b,k,2,120));if(b.containsKey("rut"))changes.put("rut",optional(b,"rut","[0-9]{7,8}-[0-9K]"));if(b.containsKey("correo"))changes.put("correo",email(b));if(b.containsKey("telefono"))changes.put("telefono",optional(b,"telefono","\\+?[0-9]{8,15}"));
        if(b.containsKey("rol")){String r=role(b.get("rol"));if(admin&&actor==id&&!Access.role(r).equals("ADMIN"))throw ApiError.conflict("No puedes quitarte el rol administrativo");changes.put("rol_id",roleId(r));}
        if(b.containsKey("activo")){if(!(b.get("activo") instanceof Boolean a))throw ApiError.bad("Estado inválido");if(admin&&actor==id&&!a)throw ApiError.conflict("No puedes desactivar tu cuenta");changes.put("activo",a);}
        if(changes.isEmpty())throw ApiError.bad("No hay cambios para guardar");
        var parts=new ArrayList<String>();var args=new ArrayList<Object>();changes.forEach((k,v)->{parts.add(k+"=?");args.add(v);});args.add(id);try{if(db.update("UPDATE usuarios SET "+String.join(",",parts)+" WHERE id=?",args.toArray())==0)throw ApiError.missing("Usuario no encontrado");}catch(DuplicateKeyException e){throw ApiError.conflict("El correo o RUT ya está registrado");}return get(id);
    }
    public void deactivate(int id,int actor){if(id==actor)throw ApiError.conflict("No puedes desactivar tu propia cuenta administrativa");if(db.update("UPDATE usuarios SET activo=false WHERE id=?",id)==0)throw ApiError.missing("Usuario no encontrado");}
}
