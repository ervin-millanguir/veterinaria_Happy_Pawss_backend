package cl.duoc.backend.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletRequest;
import cl.duoc.backend.security.Access;
import cl.duoc.backend.service.UserService;
import cl.duoc.backend.exception.ApiError;
import java.util.*;
import static cl.duoc.backend.service.Validation.*;
@RestController @RequestMapping({"/api","/api/v1"})
public class UsersController {
    private final UserService users;
    public UsersController(UserService users){this.users=users;}
    @PostMapping("/auth/registro") public ResponseEntity<?> register(@RequestBody Map<String,Object>b){return ResponseEntity.status(201).body(Map.of("mensaje","Usuario registrado correctamente","usuario",users.create(b,"dueno_mascota")));}
    @PostMapping("/auth/register") public ResponseEntity<?> legacyRegister(@RequestBody Map<String,Object>b){return ResponseEntity.status(201).body(Map.of("mensaje","Usuario registrado correctamente","usuario",users.create(b,"CLIENTE")));}
    @PostMapping("/auth/login") public Map<String,Object> login(@RequestBody Map<String,Object>b){return users.login(b);}
    @GetMapping("/auth/me") public Map<String,Object> me(HttpServletRequest req){var user=users.get(Access.id(req));var out=new LinkedHashMap<>(user);out.put("usuario",user);return out;}
    @GetMapping("/usuarios") public Object list(HttpServletRequest req){Access.require(req,"ADMIN");return users.list();}
    @PostMapping("/usuarios") public ResponseEntity<?> create(HttpServletRequest req,@RequestBody Map<String,Object>b){Access.require(req,"ADMIN");return ResponseEntity.status(201).body(users.create(b,role(b.getOrDefault("rol","dueno_mascota"))));}
    @GetMapping("/usuarios/{id}") public Object get(HttpServletRequest req,@PathVariable("id") String value){int id=id(value);if(!Access.admin(req)&&Access.id(req)!=id)throw ApiError.forbidden("Solo puedes ver tu cuenta");return users.get(id);}
    @PutMapping("/usuarios/{id}") public Object edit(HttpServletRequest req,@PathVariable("id") String value,@RequestBody Map<String,Object>b){return users.edit(id(value),b,Access.id(req),Access.admin(req));}
    @DeleteMapping("/usuarios/{id}") public ResponseEntity<Void> delete(HttpServletRequest req,@PathVariable("id") String value){Access.require(req,"ADMIN");users.deactivate(id(value),Access.id(req));return ResponseEntity.noContent().build();}
    @PatchMapping("/usuarios/{id}/desactivar") public ResponseEntity<Void> deactivate(HttpServletRequest req,@PathVariable("id") String value){return delete(req,value);}
}
