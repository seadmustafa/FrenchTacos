package al.frenchtacos.loyalty.session;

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
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "sessions")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Session {

    @Id
    @UuidGenerator
    private UUID id;
    @Enumerated(EnumType.STRING)
    private SessionKind kind;
    private UUID subjectId;
    private UUID registerId;
    private String tokenHash;
    private Instant createdAt;
    @Setter
    private Instant lastUsedAt;
    @Setter
    private Instant expiresAt;
}
