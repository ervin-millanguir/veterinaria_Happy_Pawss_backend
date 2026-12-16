package cl.duoc.backend.security;

import java.util.HashMap;
import java.util.Map;

/** Límite independiente del login, con memoria acotada y sin confiar en headers del cliente. */
public final class ContactRateLimiter {
    private record Window(long start, int count) {}
    private final Map<String, Window> windows = new HashMap<>();
    public synchronized boolean allow(String address, long now) {
        windows.entrySet().removeIf(e -> now - e.getValue().start() >= 60_000);
        var previous = windows.get(address);
        if (previous == null && windows.size() >= 5000) return false;
        var next = previous == null ? new Window(now, 1) : new Window(previous.start(), previous.count() + 1);
        windows.put(address, next);
        return next.count() <= 5;
    }
}
