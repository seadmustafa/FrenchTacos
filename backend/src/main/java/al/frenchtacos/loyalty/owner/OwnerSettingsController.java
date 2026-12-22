package al.frenchtacos.loyalty.owner;

import al.frenchtacos.loyalty.common.ApiException;
import al.frenchtacos.loyalty.common.Tokens;
import al.frenchtacos.loyalty.session.SessionKind;
import al.frenchtacos.loyalty.session.SessionService;
import al.frenchtacos.loyalty.staff.Register;
import al.frenchtacos.loyalty.staff.RegisterRepository;
import al.frenchtacos.loyalty.staff.Staff;
import al.frenchtacos.loyalty.staff.StaffRepository;
import al.frenchtacos.loyalty.visit.Product;
import al.frenchtacos.loyalty.visit.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner")
@RequiredArgsConstructor
@Tag(name = "8. Paneli: produktet, stafi dhe arkat")
@SecurityRequirement(name = "owner")
class OwnerSettingsController {

    private static final Duration PAIRING_LIFETIME = Duration.ofMinutes(15);

    private final ProductRepository products;
    private final StaffRepository staff;
    private final RegisterRepository registers;
    private final SessionService sessions;
    private final PasswordEncoder encoder;
    private final Clock clock;

    @GetMapping("/products")
    @Transactional(readOnly = true)
    @Operation(summary = "Të gjitha produktet, edhe ato joaktive")
    List<ProductView> products() {
        return products.findAllByOrderByActiveDescSortOrderAscNameAsc().stream().map(ProductView::of).toList();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Shto një produkt")
    ProductView createProduct(@Valid @RequestBody ProductRequest body) {
        return ProductView.of(products.save(Product.builder()
                .name(body.name().strip()).active(body.active()).sortOrder(body.sortOrder()).build()));
    }

    @PutMapping("/products/{id}")
    @Transactional
    @Operation(summary = "Ndrysho ose çaktivizo një produkt", description = "Produktet nuk fshihen, që historiku të mbetet i plotë.")
    ProductView updateProduct(@PathVariable UUID id, @Valid @RequestBody ProductRequest body) {
        Product product = products.findById(id).orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND"));
        product.setName(body.name().strip());
        product.setActive(body.active());
        product.setSortOrder(body.sortOrder());
        return ProductView.of(product);
    }

    @GetMapping("/staff")
    @Transactional(readOnly = true)
    @Operation(summary = "Stafi")
    List<StaffRow> staff() {
        return staff.findAllByOrderByActiveDescNameAsc().stream().map(StaffRow::of).toList();
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Shto një punonjës me PIN")
    StaffRow createStaff(@Valid @RequestBody StaffRequest body) {
        if (body.pin() == null) {
            throw ApiException.badRequest("PIN_REQUIRED");
        }
        return StaffRow.of(staff.save(Staff.builder()
                .name(body.name().strip()).active(body.active()).pinHash(encoder.encode(body.pin())).build()));
    }

    @PutMapping("/staff/{id}")
    @Transactional
    @Operation(summary = "Ndrysho emrin, PIN-in ose gjendjen",
            description = "PIN bosh e lë të vjetrin. PIN i ri ose çaktivizimi mbyll menjëherë sesionet e hapura.")
    StaffRow updateStaff(@PathVariable UUID id, @Valid @RequestBody StaffRequest body) {
        Staff member = staff.findById(id).orElseThrow(() -> ApiException.notFound("STAFF_NOT_FOUND"));
        member.setName(body.name().strip());
        member.setActive(body.active());
        if (body.pin() != null) {
            member.changePin(encoder.encode(body.pin()));
        }
        if (body.pin() != null || !body.active()) {
            sessions.closeAll(SessionKind.STAFF, id);
        }
        return StaffRow.of(member);
    }

    @GetMapping("/registers")
    @Transactional(readOnly = true)
    @Operation(summary = "Arkat dhe a janë të lidhura me një telefon")
    List<RegisterView> registers() {
        return registers.findAllByOrderByName().stream()
                .map(r -> new RegisterView(r.getId(), r.getName(), r.getPairedAt())).toList();
    }

    @PostMapping("/registers")
    @Transactional
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Shto një arkë dhe merr kodin e çiftimit", description = "Kodi shfaqet vetëm një herë dhe vlen 15 minuta.")
    PairingCode createRegister(@Valid @RequestBody RegisterRequest body) {
        return offerPairing(registers.save(new Register(body.name().strip())));
    }

    @PostMapping("/registers/{id}/pairing")
    @Transactional
    @Operation(summary = "Kod i ri çiftimi", description = "Telefoni i vjetër shkëputet menjëherë.")
    PairingCode repair(@PathVariable UUID id) {
        Register register = registers.findById(id).orElseThrow(() -> ApiException.notFound("REGISTER_NOT_FOUND"));
        sessions.closeAllOnRegister(id);
        return offerPairing(register);
    }

    @DeleteMapping("/registers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hiq një arkë dhe shkëput telefonin e saj")
    void deleteRegister(@PathVariable UUID id) {
        registers.deleteById(id);
    }

    private PairingCode offerPairing(Register register) {
        String code = Tokens.readable(8);
        Instant expiresAt = clock.instant().plus(PAIRING_LIFETIME);
        register.offerPairing(code, expiresAt);
        return new PairingCode(register.getId(), register.getName(), code, expiresAt);
    }

    record ProductView(UUID id, String name, boolean active, int sortOrder) {
        static ProductView of(Product p) {
            return new ProductView(p.getId(), p.getName(), p.isActive(), p.getSortOrder());
        }
    }

    record ProductRequest(@NotBlank @Size(max = 60) String name, boolean active, int sortOrder) {
    }

    record StaffRow(UUID id, String name, boolean active) {
        static StaffRow of(Staff s) {
            return new StaffRow(s.getId(), s.getName(), s.isActive());
        }
    }

    record StaffRequest(@NotBlank @Size(max = 60) String name, boolean active, @Pattern(regexp = "\\d{4}") String pin) {
    }

    record RegisterView(UUID id, String name, Instant pairedAt) {
    }

    record RegisterRequest(@NotBlank @Size(max = 40) String name) {
    }

    record PairingCode(UUID registerId, String registerName, String code, Instant expiresAt) {
    }
}
