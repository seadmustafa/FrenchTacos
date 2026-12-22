package al.frenchtacos.loyalty.customer;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/** Kod me 6 shifra që pret konfirmim. Për regjistrimin mban edhe të dhënat e formularit. */
@Entity
@Table(name = "login_codes")
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LoginCode {

    static final int MAX_ATTEMPTS = 5;

    @Id
    @UuidGenerator
    private UUID id;
    private String email;
    private boolean registration;
    private String name;
    @Enumerated(EnumType.STRING)
    private Language language;
    private boolean marketing;
    private String codeHash;
    private short attempts;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant closedAt;

    boolean isUsable(Instant now) {
        return closedAt == null && attempts < MAX_ATTEMPTS && expiresAt.isAfter(now);
    }

    void recordFailure() {
        attempts++;
    }

    void close(Instant now) {
        closedAt = now;
    }
}
