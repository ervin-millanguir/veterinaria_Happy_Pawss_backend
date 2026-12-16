package cl.duoc.clinica;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OwnerPetTest {
    final JdbcTemplate db = mock(JdbcTemplate.class);
    final Identity identity = mock(Identity.class);
    final ClinicalController controller = new ClinicalController(db, identity);
    final Map<String, Object> input = Map.of("nombre", "  Luna  ", "especie", "Gato", "raza", "");

    @Test void derivesOwnerFromSession() {
        when(identity.verify("Bearer prueba")).thenReturn(new Identity.Actor(3, "CLIENTE"));
        when(db.queryForObject("INSERT INTO mascotas(dueno_id,nombre,especie,raza) VALUES(?,?,?,?) RETURNING id", Integer.class, 3, "Luna", "Gato", "")).thenReturn(7);
        when(db.queryForList("SELECT id,dueno_id AS \"duenoId\",nombre,especie,raza FROM mascotas WHERE id=?", 7))
            .thenReturn(List.of(Map.of("id", 7, "duenoId", 3, "nombre", "Luna")));
        var response = controller.createOwn("Bearer prueba", input);
        assertEquals(201, response.getStatusCode().value());
        assertEquals(3, ((Map<?, ?>) response.getBody()).get("duenoId"));
        verify(identity, never()).verifyOwner(anyString(), any(), anyInt());
    }
    @Test void rejectsOwnerInjectionAndClinicalFields() {
        when(identity.verify("Bearer prueba")).thenReturn(new Identity.Actor(3, "CLIENTE"));
        for (String key : List.of("duenoId", "diagnostico", "vacuna", "id")) {
            var body = new HashMap<>(input); body.put(key, "inyectado");
            assertEquals(400, assertThrows(ApiProblem.class, () -> controller.createOwn("Bearer prueba", body)).status);
        }
        verifyNoInteractions(db);
    }
    @Test void staffStillUsesPrivilegedEndpoint() {
        when(identity.verify("Bearer prueba")).thenReturn(new Identity.Actor(2, "RECEPCIONISTA"));
        assertEquals(403, assertThrows(ApiProblem.class, () -> controller.createOwn("Bearer prueba", input)).status);
        verifyNoInteractions(db);
    }
    @Test void deniesPetBelongingToAnotherOwner() {
        when(identity.verify("Bearer prueba")).thenReturn(new Identity.Actor(4, "CLIENTE"));
        when(db.queryForList("SELECT id,dueno_id AS \"duenoId\",nombre,especie,raza FROM mascotas WHERE id=?", 7))
            .thenReturn(List.of(Map.of("id", 7, "duenoId", 3)));
        assertEquals(404, assertThrows(ApiProblem.class, () -> controller.detail("Bearer prueba", 7)).status);
    }
}
