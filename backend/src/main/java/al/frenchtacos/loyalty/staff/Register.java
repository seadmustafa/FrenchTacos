package al.frenchtacos.loyalty.staff;

import al.frenchtacos.loyalty.common.Tokens;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/** Një telefon në arkë. Pronari jep një kod çiftimi që përdoret një herë. */
@Entity
@Table(name = "registers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Register {

    @Id
    @UuidGenerator
    private UUID id;
    private String name;
    private String pairingCodeHash;
    private Instant pairingExpiresAt;
    private Instant pairedAt;

    public Register(String name) {
        this.name = name;
    }

    public void offerPairing(String code, Instant expiresAt) {
        pairingCodeHash = Tokens.sha256(code);
        pairingExpiresAt = expiresAt;
        pairedAt = null;
    }

    void completePairing(Instant now) {
        pairingCodeHash = null;
        pairingExpiresAt = null;
        pairedAt = now;
    }
}
