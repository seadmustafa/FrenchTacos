package al.frenchtacos.loyalty.owner;

import al.frenchtacos.loyalty.config.AppProperties;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
class OwnerBootstrap implements ApplicationRunner {

    private static final int MIN_PASSWORD_LENGTH = 12;

    private final OwnerRepository owners;
    private final PasswordEncoder encoder;
    private final AppProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Owner owner = properties.owner();
        if (owners.count() > 0) {
            return;
        }
        if (owner.email().isBlank()) {
            log.warn("Nuk ka ende pronar. Vendos OWNER_EMAIL dhe OWNER_PASSWORD dhe rinise aplikacionin.");
            return;
        }
        if (owner.password().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("OWNER_PASSWORD duhet të ketë të paktën " + MIN_PASSWORD_LENGTH + " shenja");
        }
        owners.save(Owner.builder()
                .name(owner.name())
                .email(owner.email().strip().toLowerCase(Locale.ROOT))
                .passwordHash(encoder.encode(owner.password()))
                .build());
        log.info("Llogaria e pronarit u krijua");
    }
}
