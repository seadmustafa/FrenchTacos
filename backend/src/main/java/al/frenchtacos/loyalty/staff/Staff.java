package al.frenchtacos.loyalty.staff;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "staff")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Staff {

    static final int MAX_ATTEMPTS = 5;
    static final Duration LOCK = Duration.ofMinutes(5);

    @Id
    @UuidGenerator
    private UUID id;
    @Setter
    private String name;
    private String pinHash;
    @Setter
    private boolean active;
    private short failedAttempts;
    private Instant lockedUntil;

    public void changePin(String hash) {
        pinHash = hash;
        clearFailures();
    }

    void recordFailure(Instant now) {
        if (++failedAttempts >= MAX_ATTEMPTS) {
            failedAttempts = 0;
            lockedUntil = now.plus(LOCK);
        }
    }

    void clearFailures() {
        failedAttempts = 0;
        lockedUntil = null;
    }
}
