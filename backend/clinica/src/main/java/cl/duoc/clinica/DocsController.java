package cl.duoc.clinica;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/clinica")
class DocsController {
    @GetMapping("/docs.json") ResponseEntity<ClassPathResource> spec(){return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(new ClassPathResource("clinical-openapi.json"));}
    @GetMapping({"/docs","/docs/"}) ResponseEntity<ClassPathResource> ui(){return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(new ClassPathResource("clinical-swagger.html"));}
    @GetMapping("/swagger.js") ResponseEntity<ClassPathResource> js(){return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/javascript")).body(new ClassPathResource("clinical-swagger.js"));}
}
