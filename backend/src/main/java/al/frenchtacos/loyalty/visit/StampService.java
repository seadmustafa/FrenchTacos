package al.frenchtacos.loyalty.visit;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.customer.Customer;
import al.frenchtacos.loyalty.customer.CustomerRepository;
import al.frenchtacos.loyalty.session.SessionPrincipal;
import al.frenchtacos.loyalty.staff.StaffRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Zemra e programit: 9 porosi me pagesë, e dhjeta falas. Çdo ndryshim bllokon më parë kartën e klientit. */
@Service
@RequiredArgsConstructor
public class StampService {

    static final Duration UNDO_WINDOW = Duration.ofMinutes(2);

    private final CustomerRepository customers;
    private final VisitRepository visits;
    private final ProductRepository products;
    private final StaffRepository staff;
    private final Clock clock;

    /** Porosi me pagesë: shton vulën, ose vetëm e regjistron vizitën kur karta është tashmë plot. */
    @Transactional
    public Receipt addPaidOrder(UUID customerId, UUID productId, UUID requestId, SessionPrincipal by) {
        Customer customer = lock(customerId);
        return replay(customer, requestId).orElseGet(() -> {
            VisitKind kind = customer.isRewardReady() ? VisitKind.PAID : VisitKind.STAMP;
            Short number = kind == VisitKind.STAMP ? customer.addStamp() : null;
            return record(customer, productId, requestId, kind, number, by);
        });
    }

    @Transactional
    public Receipt redeemReward(UUID customerId, UUID productId, UUID requestId, SessionPrincipal by) {
        Customer customer = lock(customerId);
        return replay(customer, requestId).orElseGet(() -> {
            if (!customer.isRewardReady()) {
                throw ApiException.conflict("REWARD_NOT_READY");
            }
            customer.redeemReward();
            return record(customer, productId, requestId, VisitKind.REWARD, null, by);
        });
    }

    /** Anulon vetëm vizitën e fundit të kartës, brenda 2 minutave dhe nga e njëjta arkë. */
    @Transactional
    public Receipt undo(UUID visitId, SessionPrincipal by) {
        Visit visit = visits.findById(visitId)
                .filter(v -> by.registerId().equals(v.getRegisterId()))
                .orElseThrow(() -> ApiException.notFound("VISIT_NOT_FOUND"));
        Customer customer = lock(visit.getCustomer().getId());
        Instant now = clock.instant();
        UUID latest = visits.findByCustomerIdAndVoidedAtIsNullOrderByCreatedAtDesc(customer.getId(), Limit.of(1))
                .stream().findFirst().map(Visit::getId).orElse(null);
        if (!visitId.equals(latest) || visit.getCreatedAt().plus(UNDO_WINDOW).isBefore(now)) {
            throw ApiException.conflict("UNDO_EXPIRED");
        }
        visit.cancel(now);
        switch (visit.getKind()) {
            case STAMP -> customer.removeStamp();
            case REWARD -> customer.restoreReward();
            case PAID -> { }
        }
        return Receipt.of(visit, customer);
    }

    private Customer lock(UUID customerId) {
        return customers.findForUpdate(customerId)
                .filter(Customer::isActive)
                .orElseThrow(() -> ApiException.notFound("CARD_NOT_FOUND"));
    }

    private Optional<Receipt> replay(Customer customer, UUID requestId) {
        return visits.findByRequestId(requestId)
                .filter(visit -> visit.getCustomer().getId().equals(customer.getId()))
                .map(visit -> Receipt.of(visit, customer));
    }

    private Receipt record(Customer customer, UUID productId, UUID requestId, VisitKind kind, Short number,
                           SessionPrincipal by) {
        Instant now = clock.instant();
        Product product = products.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND"));
        customer.setLastActivityAt(now);
        Visit visit = visits.save(Visit.builder()
                .requestId(requestId)
                .customer(customer)
                .product(product)
                .staff(staff.getReferenceById(by.subjectId()))
                .registerId(by.registerId())
                .kind(kind)
                .stampNumber(number)
                .createdAt(now)
                .build());
        return Receipt.of(visit, customer);
    }

    public record Receipt(UUID visitId, String customerName, String productName, VisitKind kind, int stamps,
                          Instant createdAt, Instant undoUntil) {

        static Receipt of(Visit visit, Customer customer) {
            return new Receipt(visit.getId(), customer.getName(), visit.getProduct().getName(), visit.getKind(),
                    customer.getStamps(), visit.getCreatedAt(), visit.getCreatedAt().plus(UNDO_WINDOW));
        }
    }
}
