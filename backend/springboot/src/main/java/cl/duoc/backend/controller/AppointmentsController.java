package cl.duoc.backend.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletRequest;
import cl.duoc.backend.security.Access;
import cl.duoc.backend.service.AppointmentService;
import cl.duoc.backend.exception.ApiError;
import java.util.Map;
import static cl.duoc.backend.service.Validation.id;
@RestController @RequestMapping({"/api/citas","/api/v1/citas"})
public class AppointmentsController {
    final AppointmentService appointments;
    public AppointmentsController(AppointmentService appointments){this.appointments=appointments;}
    @PostMapping public ResponseEntity<?> create(HttpServletRequest req,@RequestBody Map<String,Object>b){Access.require(req,"CLIENTE");return ResponseEntity.status(201).body(appointments.create(Access.id(req),b,req.getHeader("Authorization")));}
    @GetMapping public Object all(HttpServletRequest req){Access.require(req,"ADMIN","RECEPCIONISTA");return appointments.list(null);}
    @GetMapping("/mis-citas") public Object mine(HttpServletRequest req){Access.require(req,"CLIENTE");return appointments.list(Access.id(req));}
    @GetMapping("/{id}") public Object get(HttpServletRequest req,@PathVariable("id") String value){Access.require(req,"ADMIN","RECEPCIONISTA","CLIENTE");var c=appointments.get(id(value));if(Access.role(Access.user(req).get("rol")).equals("CLIENTE")&&((Number)c.get("usuarioId")).intValue()!=Access.id(req))throw ApiError.forbidden("No tienes permiso para consultar esta cita");return c;}
    @PatchMapping("/{id}/estado") public Object state(HttpServletRequest req,@PathVariable("id") String value,@RequestBody Map<String,Object>b){Access.require(req,"ADMIN","RECEPCIONISTA");return appointments.state(id(value),b);}
    @PatchMapping("/{id}/horario") public Object reschedule(HttpServletRequest req,@PathVariable("id") String value,@RequestBody Map<String,Object>b){Access.require(req,"ADMIN","RECEPCIONISTA");return appointments.reschedule(id(value),b);}
}
