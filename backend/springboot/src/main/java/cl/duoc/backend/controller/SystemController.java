package cl.duoc.backend.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Controller;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import cl.duoc.backend.repository.Store;
import java.util.Map;
@Controller
public class SystemController {
    final Store db;
    public SystemController(Store db){this.db=db;}
    @GetMapping({"/api/health","/api/v1/health"}) @ResponseBody public Object health(){db.one("SELECT 1 AS ok");return Map.of("status","ok","servicio","happy-paws","backend","Spring Boot");}
    @GetMapping({"/api/docs.json","/api/v1/docs.json","/api-docs.json"}) public ResponseEntity<ClassPathResource> spec(){return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(new ClassPathResource("openapi.json"));}
    @GetMapping("/api/swagger-init.js") public ResponseEntity<ClassPathResource> init(){return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/javascript")).body(new ClassPathResource("static/swagger-init.js"));}
    @GetMapping({"/api/docs","/api/docs/","/api-docs","/api-docs/"}) public ResponseEntity<ClassPathResource> ui(){return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(new ClassPathResource("static/happy-swagger.html"));}
}
