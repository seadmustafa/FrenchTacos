package al.frenchtacos.loyalty.staff;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.common.RateLimiter;
import al.frenchtacos.loyalty.common.Tokens;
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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/register")
@RequiredArgsConstructor
@Tag(name = "3. Arka", description = "Çiftimi i telefonit të arkës dhe hyrja e stafit me PIN")
class RegisterController {

    private final RegisterRepository registers;
    private final StaffRepository staff;
    private final SessionService sessions;
    private final PasswordEncoder encoder;
    private final RateLimiter limiter;
    private final Clock clock;

    @PostMapping("/pair")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Lidh këtë telefon me një arkë, me kodin që jep pronari")
    void pair(@Valid @RequestBody PairRequest body, HttpServletRequest request, HttpServletResponse response) {
        limiter.check("pair", request.getRemoteAddr(), 20);
        Instant now = clock.instant();
        String code = body.code().strip().toUpperCase(Locale.ROOT);
        Register register = registers.findByPairingCodeHash(Tokens.sha256(code))
                .filter(r -> r.getPairingExpiresAt().isAfter(now))
                .orElseThrow(() -> ApiException.badRequest("PAIRING_INVALID"));
        register.completePairing(now);
        sessions.closeAllOnRegister(register.getId());
        sessions.open(SessionKind.REGISTER, register.getId(), register.getId(), response);
    }

    @GetMapping("/roster")
    @Transactional(readOnly = true)
    @SecurityRequirement(name = "register")
    @Operation(summary = "Emri i arkës dhe stafi aktiv, për ekranin e hyrjes")
    Roster roster(@AuthenticationPrincipal SessionPrincipal device) {
        return new Roster(registerName(device), staff.findByActiveTrueOrderByName().stream()
                .map(s -> new RosterEntry(s.getId(), s.getName())).toList());
    }

    @PostMapping("/login")
    @Transactional(noRollbackFor = ApiException.class)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "register")
    @Operation(summary = "Hyrja e stafit me PIN", description = "Pas 5 gabimeve emri bllokohet për 5 minuta.")
    void login(@AuthenticationPrincipal SessionPrincipal device, @Valid @RequestBody PinLogin body,
               HttpServletResponse response) {
        Instant now = clock.instant();
        Staff member = staff.findActiveForUpdate(body.staffId())
                .orElseThrow(() -> ApiException.badRequest("PIN_WRONG"));
        if (member.getLockedUntil() != null && member.getLockedUntil().isAfter(now)) {
            throw ApiException.tooMany("PIN_LOCKED", Duration.between(now, member.getLockedUntil()).toSeconds() + 1);
        }
        if (!encoder.matches(body.pin(), member.getPinHash())) {
            member.recordFailure(now);
            throw ApiException.badRequest("PIN_WRONG");
        }
        member.clearFailures();
        sessions.open(SessionKind.STAFF, member.getId(), device.subjectId(), response);
    }

    private String registerName(SessionPrincipal device) {
        return registers.findById(device.subjectId())
                .map(Register::getName)
                .orElseThrow(() -> ApiException.unauthorized("SESSION_EXPIRED"));
    }

    record PairRequest(@NotBlank @Size(max = 20) String code) {
    }

    record Roster(String registerName, List<RosterEntry> staff) {
    }

    record RosterEntry(UUID id, String name) {
    }

    record PinLogin(@NotNull UUID staffId, @NotNull @Pattern(regexp = "\\d{4}") String pin) {
    }
}
