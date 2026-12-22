package al.frenchtacos.loyalty.customer;

import al.frenchtacos.loyalty.common.Tokens;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "customers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Customer {

    public static final int STAMPS_REQUIRED = 9;

    @Id
    @UuidGenerator
    private UUID id;
    @Setter
    private String name;
    private String email;
    @Setter
    @Enumerated(EnumType.STRING)
    private Language language;
    private String cardCode;
    private String qrToken;
    private short stamps;
    private boolean marketingOptIn;
    private Instant marketingChangedAt;
    private Instant termsAcceptedAt;
    private Instant ageConfirmedAt;
    private Instant createdAt;
    @Setter
    private Instant lastActivityAt;
    private Instant deletionRequestedAt;
    private Instant erasedAt;

    /** Regjistrimi kërkon kushtet dhe moshën 16+, ndaj të dyja marrin kohën kur klienti dërgoi formularin. */
    public static Customer register(String name, String email, Language language, boolean marketing,
                                    String cardCode, Instant consentAt, Instant now) {
        Customer customer = new Customer();
        customer.name = name;
        customer.email = email;
        customer.language = language;
        customer.cardCode = cardCode;
        customer.qrToken = Tokens.random(18);
        customer.marketingOptIn = marketing;
        customer.marketingChangedAt = consentAt;
        customer.termsAcceptedAt = consentAt;
        customer.ageConfirmedAt = consentAt;
        customer.createdAt = now;
        customer.lastActivityAt = now;
        return customer;
    }

    public boolean isActive() {
        return deletionRequestedAt == null && erasedAt == null;
    }

    public boolean isRewardReady() {
        return stamps >= STAMPS_REQUIRED;
    }

    /** @return numri i vulës së re, 1 deri në 9 */
    public short addStamp() {
        if (isRewardReady()) {
            throw new IllegalStateException("Karta është plot");
        }
        return ++stamps;
    }

    public void removeStamp() {
        stamps--;
    }

    public void redeemReward() {
        if (!isRewardReady()) {
            throw new IllegalStateException("Karta nuk është plot");
        }
        stamps = 0;
    }

    public void restoreReward() {
        stamps = STAMPS_REQUIRED;
    }

    public void setMarketing(boolean optIn, Instant now) {
        if (marketingOptIn != optIn) {
            marketingOptIn = optIn;
            marketingChangedAt = now;
        }
    }

    public void requestDeletion(Instant now) {
        deletionRequestedAt = now;
        marketingOptIn = false;
        marketingChangedAt = now;
    }

    /** Heq çdo të dhënë personale. Rreshti mbetet anonim që vizitat të numërohen në raporte. */
    public void erase(Instant now) {
        name = null;
        email = null;
        marketingOptIn = false;
        qrToken = Tokens.random(18);
        erasedAt = now;
    }
}
