package cl.duoc.backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api", "/api/v1"})
public class SaludoController {

    @GetMapping("/saludo")
    public Map<String, String> saludo(
            @RequestParam(name = "nombre", required = false) String nombre) {

        String mensaje = (nombre == null || nombre.isBlank())
                ? "Hoooooooola desde Spring Boot en EC2"
                : "Hola, " + nombre.trim() + ", desde Spring Boot en EC2";

        return Map.of(
            "mensaje", mensaje,
            "backend", "Spring Boot",
            "lenguaje", "Java"
        );
    }

    @PostMapping("/eco")
    public Map<String, Object> eco(
            @RequestBody Map<String, Object> datos) {

        return Map.of(
            "mensaje", "Datos recibidos correctamente",
            "datos", datos
        );
    }
}