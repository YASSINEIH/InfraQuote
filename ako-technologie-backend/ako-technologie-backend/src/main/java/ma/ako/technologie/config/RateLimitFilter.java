package ma.ako.technologie.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(1)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60L * 60L * 1000L; // 1 hour
    private static final int MAX_TRACKED = 10_000;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int max;

    public RateLimitFilter(AppProperties props) {
        this.max = props.rateLimit().devisPerHourPerIp();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res,
                                    FilterChain chain)
            throws ServletException, IOException {

        if (!"POST".equalsIgnoreCase(req.getMethod())
                || !"/api/devis".equals(req.getRequestURI())) {
            chain.doFilter(req, res);
            return;
        }

        // Resolved by Tomcat from the trusted proxy; never read X-Forwarded-For directly.
        String ip = req.getRemoteAddr();
        long time = Instant.now().toEpochMilli();
        if (windows.size() > MAX_TRACKED) {
            windows.values().removeIf(old -> time - old.startMs > WINDOW_MS);
        }
        Window w = windows.computeIfAbsent(ip, k -> new Window());

        synchronized (w) {
            long now = Instant.now().toEpochMilli();
            if (now - w.startMs > WINDOW_MS) {
                w.startMs = now;
                w.count = 0;
            }
            if (w.count >= max) {
                res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write(
                    "{\"success\":false,\"message\":\"Trop de requêtes. Réessayez plus tard.\"}");
                return;
            }
            w.count++;
        }
        chain.doFilter(req, res);
    }

    private static final class Window {
        long startMs = Instant.now().toEpochMilli();
        int count = 0;
    }
}