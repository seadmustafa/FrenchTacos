package al.frenchtacos.loyalty.customer;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.common.Tokens;
import al.frenchtacos.loyalty.customer.CustomerAuthController.CodeSent;
import al.frenchtacos.loyalty.customer.CustomerAuthController.LoginRequest;
import al.frenchtacos.loyalty.customer.CustomerAuthController.RegisterRequest;
import al.frenchtacos.loyalty.mail.MailService;
import al.frenchtacos.loyalty.privacy.ErasureService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
class CustomerAuthService {

    private static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_CODES_PER_HOUR = 5;

    private final CustomerRepository customers;
    private final LoginCodeRepository codes;
    private final ErasureService erasure;
    private final MailService mail;
    private final PasswordEncoder encoder;
    private final Clock clock;

    CodeSent register(RegisterRequest request) {
        return issue(LoginCode.builder()
                .email(normalize(request.email()))
                .registration(true)
                .name(request.name().strip())
                .language(request.language())
                .marketing(request.marketingOptIn())
                .build());
    }

    CodeSent login(LoginRequest request) {
        return issue(LoginCode.builder()
                .email(normalize(request.email()))
                .language(request.language())
                .build());
    }

    CodeSent resend(UUID challengeId) {
        LoginCode previous = codes.findById(challengeId)
                .filter(code -> code.getClosedAt() == null)
                .orElseThrow(() -> ApiException.badRequest("CODE_EXPIRED"));
        CodeSent sent = issue(previous.toBuilder().id(null).attempts((short) 0).build());
        previous.close(clock.instant());
        codes.save(previous);
        return sent;
    }

    /**
     * Gabimet nuk e kthejnë mbrapsht transaksionin: përndryshe numëruesi i provave do të humbiste dhe
     * kodi me 6 shifra mund të gjendej me prova të pafundme.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Customer verify(UUID challengeId, String rawCode) {
        Instant now = clock.instant();
        LoginCode code = codes.findForUpdate(challengeId)
                .filter(c -> c.isUsable(now))
                .orElseThrow(() -> ApiException.badRequest("CODE_EXPIRED"));
        if (!encoder.matches(rawCode, code.getCodeHash())) {
            code.recordFailure();
            throw ApiException.badRequest(code.isUsable(now) ? "CODE_WRONG" : "CODE_EXPIRED");
        }
        code.close(now);

        Customer existing = customers.findByEmail(code.getEmail()).orElse(null);
        if (existing != null && existing.isActive()) {
            existing.setLastActivityAt(now);
            return existing;
        }
        if (!code.isRegistration()) {
            throw ApiException.badRequest("CODE_EXPIRED");
        }
        if (existing != null) {
            // Klienti kërkoi fshirjen dhe po nis nga e para: fshirja kryhet tani, karta e re nis bosh.
            erasure.erase(existing.getId());
            customers.flush();
        }
        return customers.save(Customer.register(code.getName(), code.getEmail(), code.getLanguage(),
                code.isMarketing(), newCardCode(), code.getCreatedAt(), now));
    }

    private CodeSent issue(LoginCode draft) {
        Instant now = clock.instant();
        String email = draft.getEmail();
        List<LoginCode> recent = codes.findByEmailAndCreatedAtAfterOrderByCreatedAtDesc(
                email, now.minus(Duration.ofHours(1)));
        // Hyrja dhe regjistrimi presin veçmas: kush provon hyrjen pa kartë duhet të regjistrohet menjëherë.
        recent.stream().filter(code -> code.isRegistration() == draft.isRegistration()).findFirst().ifPresent(last -> {
            Duration wait = Duration.between(now, last.getCreatedAt().plus(RESEND_COOLDOWN));
            if (wait.isPositive()) {
                throw ApiException.tooMany("CODE_COOLDOWN", wait.toSeconds() + 1);
            }
        });
        if (recent.size() >= MAX_CODES_PER_HOUR) {
            throw ApiException.tooMany("RATE_LIMITED",
                    Duration.between(now, recent.getLast().getCreatedAt().plus(Duration.ofHours(1))).toSeconds() + 1);
        }

        String rawCode = Tokens.digits(6);
        LoginCode saved = codes.save(draft.toBuilder()
                .codeHash(encoder.encode(rawCode))
                .createdAt(now)
                .expiresAt(now.plus(CODE_LIFETIME))
                .build());
        boolean hasCard = customers.findByEmail(email).filter(Customer::isActive).isPresent();
        try {
            if (hasCard || draft.isRegistration()) {
                mail.sendCode(email, rawCode, draft.getLanguage());
            } else {
                mail.sendNoCard(email, draft.getLanguage());
            }
        } catch (MailException e) {
            log.error("Emaili me kod nuk u dërgua", e);
            codes.deleteById(saved.getId());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "MAIL_FAILED", Map.of());
        }
        return new CodeSent(saved.getId(), email, saved.getExpiresAt(), now.plus(RESEND_COOLDOWN));
    }

    private String newCardCode() {
        String code;
        do {
            code = Tokens.readable(4);
        } while (customers.existsByCardCode(code));
        return code;
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
