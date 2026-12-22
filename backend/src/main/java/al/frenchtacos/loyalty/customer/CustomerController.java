package al.frenchtacos.loyalty.customer;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.session.SessionKind;
import al.frenchtacos.loyalty.session.SessionPrincipal;
import al.frenchtacos.loyalty.session.SessionService;
import al.frenchtacos.loyalty.visit.VisitKind;
import al.frenchtacos.loyalty.visit.VisitRepository;
import al.frenchtacos.loyalty.visit.VisitView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
@Tag(name = "2. Karta e klientit", description = "Karta, historiku dhe të dhënat personale të klientit të hyrë")
@SecurityRequirement(name = "customer")
class CustomerController {

    private final CustomerRepository customers;
    private final VisitRepository visits;
    private final SessionService sessions;
    private final Clock clock;

    @GetMapping("/card")
    @Transactional(readOnly = true)
    @Operation(summary = "Karta ime: vulat, kodi QR dhe vizita e fundit")
    CardView card(@AuthenticationPrincipal SessionPrincipal me) {
        Customer customer = current(me);
        VisitView last = visits.findByCustomerIdAndVoidedAtIsNullOrderByCreatedAtDesc(customer.getId(), Limit.of(1))
                .stream().findFirst().map(VisitView::of).orElse(null);
        return new CardView(customer.getName(), customer.getLanguage(), customer.getStamps(),
                Customer.STAMPS_REQUIRED, customer.isRewardReady(), "FT-" + customer.getCardCode(),
                "FT:" + customer.getQrToken(), last);
    }

    @GetMapping("/visits")
    @Transactional(readOnly = true)
    @Operation(summary = "Historiku i porosive, më e reja e para")
    HistoryView visits(@AuthenticationPrincipal SessionPrincipal me) {
        Customer customer = current(me);
        return new HistoryView(customer.getStamps(), customer.getCreatedAt(), allVisits(customer));
    }

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    @Operation(summary = "Të dhënat që ruajmë për klientin")
    ProfileView profile(@AuthenticationPrincipal SessionPrincipal me) {
        return profileOf(current(me));
    }

    @PatchMapping("/profile")
    @Transactional
    @Operation(summary = "Ndrysho emrin, gjuhën ose ofertat me email", description = "Fushat që mungojnë mbeten si janë.")
    ProfileView update(@AuthenticationPrincipal SessionPrincipal me, @Valid @RequestBody ProfileUpdate body) {
        Customer customer = current(me);
        if (body.name() != null) {
            customer.setName(body.name().strip());
        }
        if (body.language() != null) {
            customer.setLanguage(body.language());
        }
        if (body.marketingOptIn() != null) {
            customer.setMarketing(body.marketingOptIn(), clock.instant());
        }
        return profileOf(customer);
    }

    @GetMapping("/export")
    @Transactional(readOnly = true)
    @Operation(summary = "Shkarko të gjitha të dhënat e mia si JSON")
    ResponseEntity<DataExport> export(@AuthenticationPrincipal SessionPrincipal me) {
        Customer customer = current(me);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"french-tacos-te-dhenat.json\"")
                .body(new DataExport(clock.instant(), profileOf(customer), "FT-" + customer.getCardCode(),
                        customer.getStamps(), customer.getTermsAcceptedAt(), customer.getAgeConfirmedAt(),
                        customer.getMarketingChangedAt(), allVisits(customer)));
    }

    @DeleteMapping("/account")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Kërko fshirjen e llogarisë",
            description = "Karta mbyllet menjëherë; të dhënat fshihen nga pronari ose automatikisht brenda 30 ditëve.")
    void delete(@AuthenticationPrincipal SessionPrincipal me, HttpServletRequest request, HttpServletResponse response) {
        current(me).requestDeletion(clock.instant());
        sessions.closeAll(SessionKind.CUSTOMER, me.subjectId());
        sessions.close(SessionKind.CUSTOMER, request, response);
    }

    private Customer current(SessionPrincipal me) {
        return customers.findById(me.subjectId())
                .filter(Customer::isActive)
                .orElseThrow(() -> ApiException.unauthorized("SESSION_EXPIRED"));
    }

    private List<VisitView> allVisits(Customer customer) {
        return visits.findByCustomerIdAndVoidedAtIsNullOrderByCreatedAtDesc(customer.getId(), Limit.unlimited())
                .stream().map(VisitView::of).toList();
    }

    private ProfileView profileOf(Customer customer) {
        return new ProfileView(customer.getName(), customer.getEmail(), customer.getLanguage(),
                customer.isMarketingOptIn(), customer.getCreatedAt(),
                visits.countByCustomerIdAndVoidedAtIsNull(customer.getId()),
                visits.countByCustomerIdAndKindAndVoidedAtIsNull(customer.getId(), VisitKind.REWARD));
    }

    record CardView(String name, Language language, int stamps, int stampsRequired, boolean rewardReady,
                    String cardCode, String qrPayload, VisitView lastVisit) {
    }

    record HistoryView(int stamps, Instant memberSince, List<VisitView> visits) {
    }

    record ProfileView(String name, String email, Language language, boolean marketingOptIn, Instant memberSince,
                       long visitCount, long rewardCount) {
    }

    record ProfileUpdate(@Size(max = 60) @Pattern(regexp = ".*\\S.*") String name, Language language,
                         Boolean marketingOptIn) {
    }

    record DataExport(Instant exportedAt, ProfileView profile, String cardCode, int stamps, Instant termsAcceptedAt,
                      Instant ageConfirmedAt, Instant marketingChangedAt, List<VisitView> visits) {
    }
}
