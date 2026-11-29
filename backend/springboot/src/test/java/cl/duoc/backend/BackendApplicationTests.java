package cl.duoc.backend;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import cl.duoc.backend.security.*;
import cl.duoc.backend.exception.ApiError;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
class BackendApplicationTests {
    private Tokens tokens(String audience){return new Tokens("01234567890123456789012345678901","test-issuer",audience,"1h");}
    @Test void jwtRoundTrip(){var t=tokens("test");assertEquals(5,t.verify(t.issue(5,"administrador")));}
    @Test void wrongAudience(){var token=tokens("test").issue(5,"ADMIN");assertThrows(ApiError.class,()->tokens("other").verify(token));}
    @Test void tamperedJwt(){var t=tokens("test");assertThrows(ApiError.class,()->t.verify(t.issue(5,"ADMIN")+"x"));}
    @Test void aliases(){assertEquals("ADMIN",Access.role("administrador"));assertEquals("CLIENTE",Access.role("dueno_mascota"));assertEquals("RECEPCIONISTA",Access.role("recepcionista"));}
    @Test void bcrypt(){var b=new BCryptPasswordEncoder(12);var hash=b.encode("test-only-value");assertTrue(b.matches("test-only-value",hash));assertFalse(b.matches("other-value",hash));}
}
