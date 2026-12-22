package al.frenchtacos.loyalty.common;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/** Kufizues me dritare fikse, në memorie: mjafton për një instancë të vetme. */
@Component
public class RateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(10);

    private final Cache<String, AtomicInteger> counters =
            Caffeine.newBuilder().expireAfterWrite(WINDOW).maximumSize(100_000).build();

    public void check(String scope, String key, int limit) {
        if (counters.get(scope + ':' + key, k -> new AtomicInteger()).incrementAndGet() > limit) {
            throw ApiException.tooMany("RATE_LIMITED", WINDOW.toSeconds());
        }
    }

    public void reset() {
        counters.invalidateAll();
    }
}
