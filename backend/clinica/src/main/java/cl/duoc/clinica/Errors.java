package cl.duoc.clinica;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
class Errors {
    @ExceptionHandler(ApiProblem.class) ResponseEntity<?> business(ApiProblem e){return ResponseEntity.status(e.status).body(Map.of("mensaje",e.getMessage()));}
    @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,org.springframework.web.bind.MissingServletRequestParameterException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class}) ResponseEntity<?> invalid(Exception e){return ResponseEntity.badRequest().body(Map.of("mensaje","Solicitud inválida"));}
    @ExceptionHandler(org.springframework.dao.DataAccessException.class) ResponseEntity<?> db(Exception e){return ResponseEntity.status(503).body(Map.of("mensaje","Servicio clínico temporalmente no disponible"));}
}
