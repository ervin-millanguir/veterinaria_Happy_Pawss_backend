package cl.duoc.backend.controller;

import cl.duoc.backend.security.Access;
import cl.duoc.backend.service.CategoryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import static cl.duoc.backend.service.Validation.id;

@RestController
@RequestMapping({"/api/categorias","/api/v1/categorias"})
public class CategoriesController {
    private final CategoryService categories;
    public CategoriesController(CategoryService categories) { this.categories=categories; }
    @GetMapping public Object list(@RequestParam(name="tipo",required=false) String tipo) { return categories.list(tipo); }
    @GetMapping("/{value}") public Object get(@PathVariable("value") String value) { return categories.get(id(value)); }
    @PostMapping public ResponseEntity<?> create(HttpServletRequest request,@RequestBody Map<String,Object> body) {
        Access.require(request,"ADMIN");return ResponseEntity.status(201).body(categories.save(null,body));
    }
    @PutMapping("/{value}") public Object edit(HttpServletRequest request,@PathVariable("value") String value,@RequestBody Map<String,Object> body) {
        Access.require(request,"ADMIN");return categories.save(id(value),body);
    }
    @ExceptionHandler(org.springframework.dao.DuplicateKeyException.class)
    public ResponseEntity<?> duplicate() { return ResponseEntity.status(409).body(Map.of("mensaje","Ya existe una categoría con ese nombre para el mismo tipo")); }
    @DeleteMapping("/{value}") public Object delete(HttpServletRequest request,@PathVariable("value") String value) {
        Access.require(request,"ADMIN");return categories.delete(id(value));
    }
}
