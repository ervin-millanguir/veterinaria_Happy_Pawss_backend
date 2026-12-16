package cl.duoc.backend.controller;

import cl.duoc.backend.exception.ApiError;
import cl.duoc.backend.repository.Store;
import cl.duoc.backend.security.Access;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import static cl.duoc.backend.service.Validation.*;

@RestController
@RequestMapping({"/api/contactos", "/api/v1/contactos"})
public class ContactsController {
    private final Store db;
    public ContactsController(Store db) { this.db = db; }

    @PostMapping public ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        String name = text(body, "nombre", 2, 120);
        String email = email(body);
        String message = text(body, "mensaje", 10, 2000);
        // La respuesta pública no devuelve correo ni el texto de la consulta.
        var saved = db.one("INSERT INTO contactos(nombre,correo,mensaje) VALUES(?,?,?) RETURNING id,creado_en AS \"creadoEn\"", name, email, message);
        return ResponseEntity.status(201).body(saved);
    }

    @GetMapping public Object list(HttpServletRequest request, @RequestParam(defaultValue="1") int pagina) {
        Access.require(request, "ADMIN");
        if (pagina < 1 || pagina > 10000) throw ApiError.bad("Página inválida");
        return db.list("SELECT id,nombre,correo,mensaje,creado_en AS \"creadoEn\" FROM contactos ORDER BY creado_en DESC,id DESC LIMIT 20 OFFSET ?", (pagina - 1) * 20);
    }
}
