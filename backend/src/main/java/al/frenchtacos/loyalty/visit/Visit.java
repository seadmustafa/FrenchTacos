package al.frenchtacos.loyalty.visit;

import al.frenchtacos.loyalty.customer.Customer;
import al.frenchtacos.loyalty.staff.Staff;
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

@Entity
@Table(name = "visits")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Visit {

    @Id
    @UuidGenerator
    private UUID id;
    /** E krijon telefoni i stafit; një prekje e dyfishtë ose riprovim rrjeti nuk shton dy vula. */
    private UUID requestId;
    @ManyToOne(fetch = FetchType.LAZY)
    private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY)
    private Product product;
    @ManyToOne(fetch = FetchType.LAZY)
    private Staff staff;
    private UUID registerId;
    @Enumerated(EnumType.STRING)
    private VisitKind kind;
    private Short stampNumber;
    private Instant createdAt;
    private Instant voidedAt;

    void cancel(Instant now) {
        voidedAt = now;
    }
}
