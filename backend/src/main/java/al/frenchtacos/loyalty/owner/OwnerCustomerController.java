package al.frenchtacos.loyalty.owner;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.customer.Customer;
import al.frenchtacos.loyalty.customer.CustomerRepository;
import al.frenchtacos.loyalty.customer.Language;
import al.frenchtacos.loyalty.privacy.AccessLog;
import al.frenchtacos.loyalty.privacy.AccessLog.Action;
import al.frenchtacos.loyalty.privacy.AccessLogRepository;
import al.frenchtacos.loyalty.privacy.ErasureService;
import al.frenchtacos.loyalty.session.SessionPrincipal;
import al.frenchtacos.loyalty.visit.VisitRepository;
import al.frenchtacos.loyalty.visit.VisitView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner")
@RequiredArgsConstructor
@Tag(name = "7. Paneli: klientët dhe privatësia",
        description = "Emailet shfaqen të fshehura; çdo hapje, eksport dhe fshirje shënohet në regjistrin e aksesit")
@SecurityRequirement(name = "owner")
class OwnerCustomerController {

    private static final int PAGE_SIZE = 20;

    private static final String CUSTOMER_ROWS = """
            select c.id, c.name, c.email, c.stamps, c.language, c.marketing_opt_in, c.created_at,
                   count(v.id) as visits, max(v.created_at) as last_visit_at
            from customers c
            left join visits v on v.customer_id = c.id and v.voided_at is null
            where c.erased_at is null and c.deletion_requested_at is null
            """;

    private final JdbcClient jdbc;
    private final CustomerRepository customers;
    private final VisitRepository visits;
    private final OwnerRepository owners;
    private final AccessLogRepository accessLog;
    private final ErasureService erasure;
    private final Clock clock;

    @GetMapping("/customers")
    @Transactional(readOnly = true)
    @Operation(summary = "Lista e klientëve me kërkim dhe faqe")
    CustomerPage list(@RequestParam(defaultValue = "") @Size(max = 254) String q,
                      @RequestParam(defaultValue = "0") @Min(0) int page) {
        String pattern = "%" + q.strip().toLowerCase().replaceAll("([\\\\%_])", "\\\\$1") + "%";
        List<CustomerRow> rows = jdbc.sql(CUSTOMER_ROWS + """
                        and (lower(c.name) like :q or c.email like :q)
                        group by c.id order by last_visit_at desc nulls last, c.created_at desc, c.id
                        limit :size offset :offset
                        """)
                .param("q", pattern)
                .param("size", PAGE_SIZE)
                .param("offset", (long) page * PAGE_SIZE)
                .query(CustomerRow.class).list().stream().map(CustomerRow::masked).toList();
        return jdbc.sql("""
                        select count(*) filter (where lower(name) like :q or email like :q) as matching,
                               count(*) as total,
                               count(*) filter (where stamps = 9) as rewards_ready
                        from customers where erased_at is null and deletion_requested_at is null
                        """)
                .param("q", pattern)
                .query((rs, n) -> new CustomerPage(rows, page, PAGE_SIZE, rs.getLong("matching"),
                        rs.getLong("total"), rs.getLong("rewards_ready")))
                .single();
    }

    @GetMapping("/customers/{id}")
    @Transactional
    @Operation(summary = "Hap llogarinë e plotë të një klienti", description = "Shënohet në regjistrin e aksesit.")
    CustomerDetail open(@AuthenticationPrincipal SessionPrincipal me, @PathVariable UUID id) {
        Customer customer = customers.findById(id).filter(c -> c.getErasedAt() == null)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND"));
        log(me, Action.VIEWED_CUSTOMER, customer, null);
        return new CustomerDetail(id, customer.getName(), customer.getEmail(), "FT-" + customer.getCardCode(),
                customer.getStamps(), customer.getLanguage(), customer.isMarketingOptIn(), customer.getCreatedAt(),
                customer.getDeletionRequestedAt(),
                visits.findByCustomerIdAndVoidedAtIsNullOrderByCreatedAtDesc(id, Limit.of(50)).stream()
                        .map(VisitView::of).toList());
    }

    @GetMapping("/customers.csv")
    @Transactional
    @Operation(summary = "Eksporto klientët si CSV",
            description = "Emaili i plotë del vetëm për klientët që kanë pranuar ofertat; të tjerët mbeten të fshehur.")
    ResponseEntity<byte[]> export(@AuthenticationPrincipal SessionPrincipal me) {
        List<CustomerRow> rows = jdbc.sql(CUSTOMER_ROWS + "group by c.id order by c.name, c.id")
                .query(CustomerRow.class).list();
        Csv csv = new Csv().row("Emri", "Email", "Vula", "Vizita", "Vizita e fundit", "Gjuha", "Oferta", "Në kartë që nga");
        rows.stream().map(r -> r.marketingOptIn() ? r : r.masked())
                .forEach(r -> csv.row(r.name(), r.email(), r.stamps(), r.visits(), r.lastVisitAt(), r.language(),
                        r.marketingOptIn() ? "Po" : "Jo", r.createdAt()));
        log(me, Action.EXPORTED_CUSTOMERS, null, rows.size());
        return csv.download("klientet-%s.csv".formatted(LocalDate.now(clock)));
    }

    @GetMapping("/deletion-requests")
    @Transactional(readOnly = true)
    @Operation(summary = "Kërkesat e hapura për fshirje, afati më i afërt i pari")
    List<DeletionRequest> deletionRequests() {
        return customers.findByDeletionRequestedAtIsNotNullAndErasedAtIsNullOrderByDeletionRequestedAt().stream()
                .map(c -> new DeletionRequest(c.getId(), c.getName(), c.getDeletionRequestedAt(),
                        ErasureService.deadline(c)))
                .toList();
    }

    @PostMapping("/deletion-requests/{customerId}/complete")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Fshi të dhënat e klientit që e ka kërkuar", description = "Nuk kthehet mbrapsht.")
    void erase(@AuthenticationPrincipal SessionPrincipal me, @PathVariable UUID customerId) {
        Customer customer = customers.findById(customerId)
                .filter(c -> c.getDeletionRequestedAt() != null)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND"));
        erasure.erase(customerId);
        log(me, Action.ERASED_CUSTOMER, customer, null);
    }

    @GetMapping("/access-log")
    @Transactional(readOnly = true)
    @Operation(summary = "Kush pa, eksportoi ose fshiu të dhëna klientësh")
    List<AccessEntry> accessLog(@RequestParam(defaultValue = "50") @Min(1) int limit) {
        return accessLog.findByOrderByCreatedAtDesc(Limit.of(Math.min(limit, 200))).stream()
                .map(l -> new AccessEntry(l.getId(), l.getActor(), l.getAction(),
                        l.getCustomer() == null ? null : l.getCustomer().getName(), l.getAmount(), l.getCreatedAt()))
                .toList();
    }

    private void log(SessionPrincipal me, Action action, Customer customer, Integer amount) {
        String actor = owners.findById(me.subjectId()).map(Owner::getName)
                .orElseThrow(() -> ApiException.unauthorized("SESSION_EXPIRED"));
        accessLog.save(AccessLog.builder()
                .actor(actor).action(action).customer(customer).amount(amount).createdAt(clock.instant()).build());
    }

    record CustomerRow(UUID id, String name, String email, int stamps, String language, boolean marketingOptIn,
                       Instant createdAt, long visits, Instant lastVisitAt) {

        CustomerRow masked() {
            String hidden = email.charAt(0) + "•••" + email.substring(email.indexOf('@'));
            return new CustomerRow(id, name, hidden, stamps, language, marketingOptIn, createdAt, visits, lastVisitAt);
        }
    }

    record CustomerPage(List<CustomerRow> items, int page, int pageSize, long matching, long total,
                        long rewardsReady) {
    }

    record CustomerDetail(UUID id, String name, String email, String cardCode, int stamps, Language language,
                          boolean marketingOptIn, Instant createdAt, Instant deletionRequestedAt,
                          List<VisitView> visits) {
    }

    record DeletionRequest(UUID customerId, String name, Instant requestedAt, Instant deadline) {
    }

    record AccessEntry(UUID id, String actor, Action action, String customerName, Integer amount, Instant createdAt) {
    }
}
