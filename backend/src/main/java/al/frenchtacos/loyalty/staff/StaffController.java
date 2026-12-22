package al.frenchtacos.loyalty.staff;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.config.AppProperties;
import al.frenchtacos.loyalty.customer.Customer;
import al.frenchtacos.loyalty.customer.CustomerRepository;
import al.frenchtacos.loyalty.session.SessionKind;
import al.frenchtacos.loyalty.session.SessionPrincipal;
import al.frenchtacos.loyalty.session.SessionService;
import al.frenchtacos.loyalty.visit.ProductRepository;
import al.frenchtacos.loyalty.visit.StampService;
import al.frenchtacos.loyalty.visit.StampService.Receipt;
import al.frenchtacos.loyalty.visit.VisitKind;
import al.frenchtacos.loyalty.visit.VisitRepository;
import al.frenchtacos.loyalty.visit.VisitView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
@Tag(name = "4. Stafi", description = "Skanimi i kartës, vulat dhe porosia falas")
@SecurityRequirement(name = "staff")
class StaffController {

    private final StaffRepository staff;
    private final RegisterRepository registers;
    private final CustomerRepository customers;
    private final VisitRepository visits;
    private final ProductRepository products;
    private final StampService stamps;
    private final SessionService sessions;
    private final AppProperties properties;
    private final Clock clock;

    @GetMapping("/me")
    @Transactional(readOnly = true)
    @Operation(summary = "Kush është në arkë dhe numrat e sotëm të arkës")
    StaffView me(@AuthenticationPrincipal SessionPrincipal me) {
        Staff member = staff.findById(me.subjectId()).filter(Staff::isActive)
                .orElseThrow(() -> ApiException.unauthorized("SESSION_EXPIRED"));
        String register = registers.findById(me.registerId()).map(Register::getName)
                .orElseThrow(() -> ApiException.unauthorized("SESSION_EXPIRED"));
        Instant today = LocalDate.now(clock.withZone(properties.zone())).atStartOfDay(properties.zone()).toInstant();
        return new StaffView(member.getName(), register,
                visits.countByRegisterIdAndKindAndVoidedAtIsNullAndCreatedAtGreaterThanEqual(
                        me.registerId(), VisitKind.STAMP, today),
                visits.countByRegisterIdAndKindAndVoidedAtIsNullAndCreatedAtGreaterThanEqual(
                        me.registerId(), VisitKind.REWARD, today));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Dil nga arka")
    void logout(HttpServletRequest request, HttpServletResponse response) {
        sessions.close(SessionKind.STAFF, request, response);
    }

    @GetMapping("/products")
    @Transactional(readOnly = true)
    @Operation(summary = "Produktet aktive për zgjedhje në arkë")
    List<ProductView> products() {
        return products.findByActiveTrueOrderBySortOrderAscNameAsc().stream()
                .map(p -> new ProductView(p.getId(), p.getName())).toList();
    }

    @PostMapping("/cards/lookup")
    @Transactional(readOnly = true)
    @Operation(summary = "Gjej kartën nga kodi QR, kodi FT-XXXX ose emaili",
            description = "POST që emaili i klientit të mos përfundojë në URL dhe në log-e.")
    CustomerCard lookup(@Valid @RequestBody LookupRequest body) {
        Customer customer = find(body.query().strip())
                .filter(Customer::isActive)
                .orElseThrow(() -> ApiException.notFound("CARD_NOT_FOUND"));
        List<VisitView> recent = visits
                .findByCustomerIdAndVoidedAtIsNullOrderByCreatedAtDesc(customer.getId(), Limit.of(2))
                .stream().map(VisitView::of).toList();
        return new CustomerCard(customer.getId(), customer.getName(), customer.getCardCode(), customer.getStamps(),
                Customer.STAMPS_REQUIRED, customer.isRewardReady(), recent);
    }

    @PostMapping("/cards/{customerId}/stamps")
    @Operation(summary = "Regjistro një porosi me pagesë",
            description = "Shton një vulë. Nëse karta është plot, vizita regjistrohet pa vulë dhe dhurata mbetet.")
    Receipt stamp(@AuthenticationPrincipal SessionPrincipal me, @PathVariable UUID customerId,
                  @Valid @RequestBody OrderRequest body) {
        return stamps.addPaidOrder(customerId, body.productId(), body.requestId(), me);
    }

    @PostMapping("/cards/{customerId}/rewards")
    @Operation(summary = "Jep porosinë falas dhe nis kartën nga e para")
    Receipt reward(@AuthenticationPrincipal SessionPrincipal me, @PathVariable UUID customerId,
                   @Valid @RequestBody OrderRequest body) {
        return stamps.redeemReward(customerId, body.productId(), body.requestId(), me);
    }

    @PostMapping("/visits/{visitId}/undo")
    @Operation(summary = "Anulo vulën ose dhuratën e fundit brenda 2 minutave")
    Receipt undo(@AuthenticationPrincipal SessionPrincipal me, @PathVariable UUID visitId) {
        return stamps.undo(visitId, me);
    }

    private Optional<Customer> find(String query) {
        if (query.startsWith("FT:")) {
            return customers.findByQrToken(query.substring(3));
        }
        if (query.contains("@")) {
            return customers.findByEmail(query.toLowerCase(Locale.ROOT));
        }
        return customers.findByCardCode(query.toUpperCase(Locale.ROOT).replaceFirst("^FT-?(?=.{4}$)", ""));
    }

    record StaffView(String name, String registerName, long stampsToday, long rewardsToday) {
    }

    record ProductView(UUID id, String name) {
    }

    record LookupRequest(@NotBlank @Size(max = 254) String query) {
    }

    record CustomerCard(UUID customerId, String name, String cardCode, int stamps, int stampsRequired,
                        boolean rewardReady, List<VisitView> recentVisits) {
    }

    /** @param requestId UUID i ri për çdo porosi; i njëjti UUID në riprovim */
    record OrderRequest(@NotNull UUID productId, @NotNull UUID requestId) {
    }
}
