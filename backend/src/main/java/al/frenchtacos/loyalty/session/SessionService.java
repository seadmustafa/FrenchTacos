package al.frenchtacos.loyalty.session;

import al.frenchtacos.loyalty.common.Tokens;
import al.frenchtacos.loyalty.config.AppProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.WebUtils;

@Service
@RequiredArgsConstructor
public class SessionService {

    private static final Duration TOUCH_INTERVAL = Duration.ofHours(1);

    private final SessionRepository sessions;
    private final AppProperties properties;
    private final Clock clock;

    /** Hap sesionin dhe vendos cookie-n; tokeni i plotë ekziston vetëm në telefonin e përdoruesit. */
    @Transactional
    public void open(SessionKind kind, UUID subjectId, UUID registerId, HttpServletResponse response) {
        String token = Tokens.random(32);
        Instant now = clock.instant();
        sessions.save(Session.builder()
                .kind(kind)
                .subjectId(subjectId)
                .registerId(registerId)
                .tokenHash(Tokens.sha256(token))
                .createdAt(now)
                .lastUsedAt(now)
                .expiresAt(now.plus(kind.getLifetime()))
                .build());
        writeCookie(kind, token, kind.getLifetime(), response);
    }

    @Transactional
    public Optional<SessionPrincipal> authenticate(
            SessionKind kind, HttpServletRequest request, HttpServletResponse response) {
        Cookie cookie = WebUtils.getCookie(request, kind.getCookie());
        if (cookie == null) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        return sessions.findByTokenHashAndKind(Tokens.sha256(cookie.getValue()), kind)
                .filter(session -> session.getExpiresAt().isAfter(now))
                .map(session -> {
                    if (session.getLastUsedAt().plus(TOUCH_INTERVAL).isBefore(now)) {
                        session.setLastUsedAt(now);
                        session.setExpiresAt(now.plus(kind.getLifetime()));
                        writeCookie(kind, cookie.getValue(), kind.getLifetime(), response);
                    }
                    return new SessionPrincipal(kind, session.getSubjectId(), session.getRegisterId());
                });
    }

    @Transactional
    public void close(SessionKind kind, HttpServletRequest request, HttpServletResponse response) {
        Cookie cookie = WebUtils.getCookie(request, kind.getCookie());
        if (cookie != null) {
            sessions.deleteByTokenHash(Tokens.sha256(cookie.getValue()));
        }
        writeCookie(kind, "", Duration.ZERO, response);
    }

    @Transactional
    public void closeAll(SessionKind kind, UUID subjectId) {
        sessions.deleteBySubject(kind, subjectId);
    }

    /** Shkëput telefonin e arkës dhe çdo punonjës që ka hyrë prej tij. */
    @Transactional
    public void closeAllOnRegister(UUID registerId) {
        sessions.deleteByRegister(registerId);
    }

    @Transactional
    public void purgeExpired() {
        sessions.deleteExpired(clock.instant());
    }

    private void writeCookie(SessionKind kind, String value, Duration maxAge, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(kind.getCookie(), value)
                .httpOnly(true)
                .secure(properties.secureCookies())
                .sameSite("Strict")
                .path("/api")
                .maxAge(maxAge)
                .build()
                .toString());
    }
}
