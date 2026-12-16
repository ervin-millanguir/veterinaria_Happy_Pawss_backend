package cl.duoc.backend;
import cl.duoc.backend.security.ContactRateLimiter;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ContactRateLimiterTest {
    @Test void limitsAndRenewsWindow() {
        var limiter = new ContactRateLimiter();
        for (int n = 0; n < 5; n++) assertTrue(limiter.allow("127.0.0.1", 1000));
        assertFalse(limiter.allow("127.0.0.1", 1001));
        assertTrue(limiter.allow("127.0.0.1", 61000));
    }
    @Test void separatesAddresses() {
        var limiter = new ContactRateLimiter();
        for (int n = 0; n < 6; n++) limiter.allow("127.0.0.1", 1000);
        assertTrue(limiter.allow("127.0.0.2", 1000));
    }
}
