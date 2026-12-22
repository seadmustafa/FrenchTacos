package al.frenchtacos.loyalty.session;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Rruga e kërkesës cakton rolin, dhe roli cakton cookie-n që lexohet. */
@RequiredArgsConstructor
public class SessionAuthenticationFilter extends OncePerRequestFilter {

    private final SessionService sessions;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Stream.of(SessionKind.values())
                .filter(kind -> request.getRequestURI().startsWith(kind.getPath() + "/"))
                .findFirst()
                .flatMap(kind -> sessions.authenticate(kind, request, response))
                .ifPresent(principal -> {
                    var authority = new SimpleGrantedAuthority("ROLE_" + principal.kind().name());
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(
                            UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of(authority)));
                    SecurityContextHolder.setContext(context);
                });
        chain.doFilter(request, response);
    }
}
