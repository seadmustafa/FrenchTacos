package al.frenchtacos.loyalty.privacy;

import al.frenchtacos.loyalty.customer.Customer;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/** Kush pa, eksportoi ose fshiu të dhëna klientësh. Emri i klientit nuk kopjohet këtu, që të zhduket me fshirjen. */
@Entity
@Table(name = "access_log")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class AccessLog {

    public static final String SYSTEM = "Sistemi";

    @Id
    @UuidGenerator
    private UUID id;
    private String actor;
    @Enumerated(EnumType.STRING)
    private Action action;
    @ManyToOne(fetch = FetchType.LAZY)
    private Customer customer;
    private Integer amount;
    private Instant createdAt;

    public enum Action {
        VIEWED_CUSTOMER, EXPORTED_CUSTOMERS, ERASED_CUSTOMER, ERASED_INACTIVE, ERASED_OVERDUE
    }
}
