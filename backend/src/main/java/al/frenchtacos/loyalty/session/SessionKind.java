package al.frenchtacos.loyalty.session;

import java.time.Duration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Çdo rol ka cookie-n e vet, që pronari dhe stafi të mund të punojnë në të njëjtin shfletues. */
@Getter
@RequiredArgsConstructor
public enum SessionKind {
    CUSTOMER("ft_customer", "/api/customer", Duration.ofDays(365)),
    REGISTER("ft_register", "/api/register", Duration.ofDays(365)),
    STAFF("ft_staff", "/api/staff", Duration.ofHours(12)),
    OWNER("ft_owner", "/api/owner", Duration.ofHours(8));

    private final String cookie;
    private final String path;
    private final Duration lifetime;
}
