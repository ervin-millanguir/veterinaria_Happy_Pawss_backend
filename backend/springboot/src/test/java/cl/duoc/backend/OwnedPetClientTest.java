package cl.duoc.backend;

import cl.duoc.backend.exception.ApiError;
import cl.duoc.backend.service.OwnedPetClient;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class OwnedPetClientTest {
    HttpServer server;
    OwnedPetClient client;
    AtomicReference<String> auth = new AtomicReference<>();
    int status = 200;
    String response = "{\"id\":7,\"duenoId\":3,\"nombre\":\"Luna\",\"especie\":\"Gato\"}";
    @BeforeEach void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/clinica/mascotas/7", exchange -> {
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        client = new OwnedPetClient("http://127.0.0.1:" + server.getAddress().getPort());
    }
    @AfterEach void stop() { server.stop(0); }
    @Test void forwardsSessionAndChecksOwner() {
        assertEquals("Luna", client.find(7, 3, "Bearer ficticio").get("nombre"));
        assertEquals("Bearer ficticio", auth.get());
    }
    @Test void rejectsAnotherOwnerEvenIfRemoteReturnsPet() {
        assertEquals(404, assertThrows(ApiError.class, () -> client.find(7, 4, "Bearer ficticio")).status);
    }
    @Test void rejectsMismatchedPetId() {
        response = response.replace("\"id\":7", "\"id\":8");
        assertEquals(404, assertThrows(ApiError.class, () -> client.find(7, 3, "Bearer ficticio")).status);
    }
    @Test void preservesNotFoundAndExpiredSession() {
        status = 404;
        assertEquals(404, assertThrows(ApiError.class, () -> client.find(7, 3, "Bearer ficticio")).status);
        status = 401;
        assertEquals(401, assertThrows(ApiError.class, () -> client.find(7, 3, "Bearer ficticio")).status);
    }
    @Test void failsClosedWhenClinicUnavailable() {
        status = 503;
        assertEquals(503, assertThrows(ApiError.class, () -> client.find(7, 3, "Bearer ficticio")).status);
    }
}
