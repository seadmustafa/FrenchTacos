package al.frenchtacos.loyalty.owner;

import al.frenchtacos.loyalty.owner.DashboardService.Dashboard;
import al.frenchtacos.loyalty.visit.VisitKind;
import al.frenchtacos.loyalty.visit.VisitRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner")
@RequiredArgsConstructor
@Tag(name = "6. Paneli: përmbledhja")
@SecurityRequirement(name = "owner")
class DashboardController {

    private final DashboardService dashboard;
    private final VisitRepository visits;

    @GetMapping("/dashboard")
    @Operation(summary = "Treguesit, vizitat në ditë dhe produktet më të porositura")
    Dashboard dashboard(@RequestParam(defaultValue = "30") @Min(1) @Max(366) int days) {
        return dashboard.load(days);
    }

    @GetMapping("/visits/recent")
    @Transactional(readOnly = true)
    @Operation(summary = "Vizitat e fundit në lokal")
    List<RecentVisit> recent() {
        return visits.findByVoidedAtIsNullOrderByCreatedAtDesc(Limit.of(8)).stream()
                .map(v -> new RecentVisit(v.getId(), v.getCreatedAt(), v.getCustomer().getName(),
                        v.getProduct().getName(), v.getKind(), v.getStampNumber(), v.getStaff().getName()))
                .toList();
    }

    @GetMapping("/report.csv")
    @Operation(summary = "Raporti i vizitave në ditë si CSV")
    ResponseEntity<byte[]> report(@RequestParam(defaultValue = "30") @Min(1) @Max(366) int days) {
        Dashboard data = dashboard.load(days);
        Csv csv = new Csv().row("Data", "Vizita");
        data.daily().forEach(d -> csv.row(d.day(), d.visits()));
        csv.row("Gjithsej", data.totals().visits())
                .row("Porosi falas", data.totals().rewards())
                .row("Klientë të rinj", data.totals().newCustomers());
        return csv.download("raporti-%s-%s.csv".formatted(data.from(), data.to()));
    }

    /** @param customerName {@code null} kur llogaria është fshirë */
    record RecentVisit(UUID id, Instant createdAt, String customerName, String productName, VisitKind kind,
                       Short stampNumber, String staffName) {
    }
}
