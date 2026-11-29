package cl.duoc.backend.exception;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
@RestControllerAdvice
public class ApiAdvice {
    @ExceptionHandler(ApiError.class) public ResponseEntity<?> api(ApiError e) { return ResponseEntity.status(e.status).body(Map.of("mensaje",e.getMessage())); }
    @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class}) public ResponseEntity<?> invalid(Exception e) { return ResponseEntity.badRequest().body(Map.of("mensaje","Datos inválidos")); }
    @ExceptionHandler(DataAccessException.class) public ResponseEntity<?> database(DataAccessException e) {
        Throwable cause=e.getMostSpecificCause();
        String state=cause instanceof java.sql.SQLException sql ? sql.getSQLState() : "";
        if ("23505".equals(state)) return ResponseEntity.status(409).body(Map.of("mensaje","Registro duplicado o horario no disponible"));
        if ("23503".equals(state)) return ResponseEntity.status(409).body(Map.of("mensaje","Registro relacionado con otros datos"));
        if (state!=null && (state.startsWith("22") || state.equals("23514"))) return ResponseEntity.badRequest().body(Map.of("mensaje","Datos inválidos"));
        return ResponseEntity.status(503).body(Map.of("mensaje","No es posible acceder a los datos en este momento"));
    }
}
