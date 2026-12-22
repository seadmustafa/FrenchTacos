package al.frenchtacos.loyalty.customer;

import al.frenchtacos.loyalty.common.RateLimiter;
import al.frenchtacos.loyalty.session.SessionKind;
import al.frenchtacos.loyalty.session.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "1. Hyrja e klientit", description = "Regjistrim dhe hyrje me kod 6-shifror në email, pa fjalëkalim")
class CustomerAuthController {

    private final CustomerAuthService service;
    private final SessionService sessions;
    private final RateLimiter limiter;

    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Vendos cookie-n XSRF-TOKEN para kërkesës së parë që ndryshon të dhëna")
    void csrf() {
        // Cookie-n e vendos filtri i Spring Security.
    }

    @PostMapping("/register")
    @Operation(summary = "Hapi 1: dërgo emrin dhe emailin, merr kodin me email")
    CodeSent register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        limiter.check("code", request.getRemoteAddr(), 20);
        return service.register(body);
    }

    @PostMapping("/login")
    @Operation(summary = "Ke kartë: merr një kod të ri", description = "Përgjigjja është e njëjtë edhe kur emaili nuk ka kartë.")
    CodeSent login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        limiter.check("code", request.getRemoteAddr(), 20);
        return service.login(body);
    }

    @PostMapping("/resend")
    @Operation(summary = "Dërgo përsëri kodin (një herë në 60 sekonda)")
    CodeSent resend(@Valid @RequestBody ResendRequest body, HttpServletRequest request) {
        limiter.check("code", request.getRemoteAddr(), 20);
        return service.resend(body.challengeId());
    }

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hapi 2: konfirmo kodin dhe hap kartën", description = "Kodi mbyllet pas 5 provave të gabuara.")
    void verify(@Valid @RequestBody VerifyRequest body, HttpServletRequest request, HttpServletResponse response) {
        limiter.check("verify", request.getRemoteAddr(), 60);
        Customer customer = service.verify(body.challengeId(), body.code());
        sessions.open(SessionKind.CUSTOMER, customer.getId(), null, response);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Dil nga karta në këtë telefon")
    void logout(HttpServletRequest request, HttpServletResponse response) {
        sessions.close(SessionKind.CUSTOMER, request, response);
    }

    record RegisterRequest(
            @NotBlank @Size(max = 60) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @AssertTrue boolean ageConfirmed,
            @AssertTrue boolean termsAccepted,
            boolean marketingOptIn,
            @NotNull Language language) {
    }

    record LoginRequest(@NotBlank @Email @Size(max = 254) String email, @NotNull Language language) {
    }

    record ResendRequest(@NotNull UUID challengeId) {
    }

    record VerifyRequest(@NotNull UUID challengeId, @NotNull @Pattern(regexp = "\\d{6}") String code) {
    }

    record CodeSent(UUID challengeId, String email, Instant expiresAt, Instant resendAt) {
    }
}
