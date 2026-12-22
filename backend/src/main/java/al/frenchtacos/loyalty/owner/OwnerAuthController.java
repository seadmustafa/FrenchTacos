package al.frenchtacos.loyalty.owner;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.common.RateLimiter;
import al.frenchtacos.loyalty.session.SessionKind;
import al.frenchtacos.loyalty.session.SessionPrincipal;
import al.frenchtacos.loyalty.session.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner")
@Tag(name = "5. Hyrja e pronarit")
class OwnerAuthController {

    private final OwnerRepository owners;
    private final SessionService sessions;
    private final PasswordEncoder encoder;
    private final RateLimiter limiter;
    /** Krahasohet kur emaili nuk ekziston, që koha e përgjigjes të mos e tregojë. */
    private final String dummyHash;

    OwnerAuthController(OwnerRepository owners, SessionService sessions, PasswordEncoder encoder,
                        RateLimiter limiter) {
        this.owners = owners;
        this.sessions = sessions;
        this.encoder = encoder;
        this.limiter = limiter;
        this.dummyHash = encoder.encode("dummy");
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hyr në panel me email dhe fjalëkalim")
    void login(@Valid @RequestBody OwnerLogin body, HttpServletRequest request, HttpServletResponse response) {
        limiter.check("owner", request.getRemoteAddr(), 10);
        Owner owner = owners.findByEmail(body.email().strip().toLowerCase(Locale.ROOT)).orElse(null);
        boolean matches = encoder.matches(body.password(), owner == null ? dummyHash : owner.getPasswordHash());
        if (owner == null || !matches) {
            throw ApiException.badRequest("LOGIN_WRONG");
        }
        sessions.open(SessionKind.OWNER, owner.getId(), null, response);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "owner")
    @Operation(summary = "Dil nga paneli")
    void logout(HttpServletRequest request, HttpServletResponse response) {
        sessions.close(SessionKind.OWNER, request, response);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "owner")
    @Operation(summary = "Pronari i hyrë")
    OwnerView me(@AuthenticationPrincipal SessionPrincipal me) {
        return owners.findById(me.subjectId()).map(o -> new OwnerView(o.getName()))
                .orElseThrow(() -> ApiException.unauthorized("SESSION_EXPIRED"));
    }

    record OwnerLogin(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 72) String password) {
    }

    record OwnerView(String name) {
    }
}
