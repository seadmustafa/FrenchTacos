package al.frenchtacos.loyalty.privacy;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.customer.Customer;
import al.frenchtacos.loyalty.customer.CustomerRepository;
import al.frenchtacos.loyalty.customer.LoginCodeRepository;
import al.frenchtacos.loyalty.session.SessionKind;
import al.frenchtacos.loyalty.session.SessionService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ErasureService {

    /** Afati që i premtojmë klientit te ekrani "Të dhënat e mia". */
    public static final Duration DEADLINE = Duration.ofDays(30);

    private final CustomerRepository customers;
    private final LoginCodeRepository codes;
    private final SessionService sessions;
    private final Clock clock;

    @Transactional
    public void erase(UUID customerId) {
        Customer customer = customers.findForUpdate(customerId)
                .filter(c -> c.getErasedAt() == null)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND"));
        String email = customer.getEmail();
        customer.erase(clock.instant());
        customers.flush();
        codes.deleteByEmail(email);
        sessions.closeAll(SessionKind.CUSTOMER, customerId);
    }

    public static Instant deadline(Customer customer) {
        return customer.getDeletionRequestedAt().plus(DEADLINE);
    }
}
