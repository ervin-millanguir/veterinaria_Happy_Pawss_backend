package cl.duoc.backend.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletRequest;
import cl.duoc.backend.security.Access;
import cl.duoc.backend.service.CatalogService;
import java.util.Map;
@RestController @RequestMapping({"/api/{resource:productos|servicios}","/api/v1/{resource:productos|servicios}"})
public class CatalogController {
    final CatalogService catalog;
    public CatalogController(CatalogService catalog){this.catalog=catalog;}
    @GetMapping public Object list(@PathVariable("resource") String t){return catalog.list(t);}
    @GetMapping("/{id}") public Object get(@PathVariable("resource") String t,@PathVariable("id") String id){return catalog.get(t,catalog.catalogId(t,id));}
    @PostMapping public ResponseEntity<?> create(@PathVariable("resource") String t,HttpServletRequest req,@RequestBody Map<String,Object>b){Access.require(req,"ADMIN");return ResponseEntity.status(201).body(catalog.save(t,null,b));}
    @PutMapping("/{id}") public Object edit(@PathVariable("resource") String t,@PathVariable("id") String id,HttpServletRequest req,@RequestBody Map<String,Object>b){Access.require(req,"ADMIN");return catalog.save(t,catalog.catalogId(t,id),b);}
    @DeleteMapping("/{id}") public Object delete(@PathVariable("resource") String t,@PathVariable("id") String id,HttpServletRequest req){Access.require(req,"ADMIN");return catalog.delete(t,catalog.catalogId(t,id));}
}
