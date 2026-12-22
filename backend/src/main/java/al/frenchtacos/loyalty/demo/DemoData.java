package al.frenchtacos.loyalty.demo;

import al.frenchtacos.loyalty.common.Tokens;
import al.frenchtacos.loyalty.config.AppProperties;
import al.frenchtacos.loyalty.customer.Customer;
import al.frenchtacos.loyalty.owner.Owner;
import al.frenchtacos.loyalty.owner.OwnerRepository;
import al.frenchtacos.loyalty.privacy.AccessLog;
import al.frenchtacos.loyalty.privacy.AccessLogRepository;
import al.frenchtacos.loyalty.staff.Register;
import al.frenchtacos.loyalty.staff.RegisterRepository;
import al.frenchtacos.loyalty.staff.Staff;
import al.frenchtacos.loyalty.staff.StaffRepository;
import al.frenchtacos.loyalty.visit.Product;
import al.frenchtacos.loyalty.visit.ProductRepository;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Të dhëna të shpikura për provë lokale. Aktivizohet vetëm me profilin {@code demo} dhe në databazë bosh. */
@Slf4j
@Component
@Profile("demo")
@Order(2)
@RequiredArgsConstructor
class DemoData implements ApplicationRunner {

    private static final String[] NAMES = {"Gent", "Elira", "Blerim", "Sara", "Ardit", "Jonida", "Marco", "Dorina",
            "Luan", "Mira", "Endri", "Anisa", "Kledi", "Teuta", "Ilir", "Bora", "Altin", "Sofia", "Erion", "Drita"};
    private static final String[] DOMAINS = {"example.com", "example.org", "example.net"};
    private static final int CUSTOMERS = 140;
    private static final int HISTORY_DAYS = 110;
    /** Dorina ka kërkuar fshirjen, që pronari ta shohë rrjedhën e plotë. */
    private static final int LEAVING = 8;

    private final OwnerRepository owners;
    private final StaffRepository staff;
    private final RegisterRepository registers;
    private final ProductRepository products;
    private final AccessLogRepository accessLog;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;
    private final AppProperties properties;
    private final Clock clock;

    /** Një kartë gjatë simulimit; {@code weight} dallon klientët e rregullt nga ata të rastit. */
    private static final class Card {
        private final UUID id = UUID.randomUUID();
        private final int joinedDay;
        private final double weight;
        private int stamps;

        private Card(int joinedDay, double weight) {
            this.joinedDay = joinedDay;
            this.weight = weight;
        }
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (staff.count() > 0) {
            return;
        }
        Random random = new Random(9);
        if (owners.count() == 0) {
            owners.save(Owner.builder().name("Besnik").email("besnik@example.com")
                    .passwordHash(encoder.encode("frenchtacos-demo")).build());
        }
        List<UUID> staffIds = List.of(addStaff("Ermal", "1111"), addStaff("Klea", "2222"), addStaff("Dritan", "3333"));
        Register register = new Register("Arka 1");
        register.offerPairing("ARKADEMO", clock.instant().plus(Duration.ofDays(3650)));
        registers.saveAndFlush(register);
        List<UUID> productIds = new ArrayList<>();
        for (String name : List.of("Tacos pule", "Tacos mish", "Tacos mix", "Tacos cordon bleu", "Patate të skuqura")) {
            productIds.add(products.saveAndFlush(Product.builder()
                    .name(name).active(true).sortOrder((productIds.size() + 1) * 10).build()).getId());
        }
        staff.flush();

        List<Card> cards = addCustomers(random);
        addVisits(cards, staffIds, productIds, register.getId(), random);
        jdbc.update("""
                update customers c set last_activity_at = greatest(c.created_at, coalesce(
                    (select max(v.created_at) from visits v where v.customer_id = c.id), c.created_at))""");
        accessLog.save(AccessLog.builder().actor("Besnik").action(AccessLog.Action.EXPORTED_CUSTOMERS)
                .amount(120).createdAt(clock.instant().minus(Duration.ofDays(2))).build());
        log.info("Të dhënat demo u krijuan: {} klientë", cards.size());
    }

    private UUID addStaff(String name, String pin) {
        return staff.save(Staff.builder().name(name).active(true).pinHash(encoder.encode(pin)).build()).getId();
    }

    private List<Card> addCustomers(Random random) {
        List<Card> cards = new ArrayList<>();
        cards.add(new Card(0, 3));
        for (int i = 1; i < CUSTOMERS; i++) {
            double weight = i == LEAVING ? 0 : 0.2 + Math.pow(random.nextDouble(), 3) * 4;
            cards.add(new Card(random.nextInt(HISTORY_DAYS), weight));
        }
        Set<String> uniqueCodes = new LinkedHashSet<>(List.of("7K2Q"));
        while (uniqueCodes.size() < CUSTOMERS) {
            uniqueCodes.add(Tokens.readable(4));
        }
        List<String> codes = new ArrayList<>(uniqueCodes);
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            String name = i == 0 ? "Arta" : NAMES[(i - 1) % NAMES.length];
            String email = name.toLowerCase() + (i <= NAMES.length ? "" : i) + "@" + DOMAINS[i % DOMAINS.length];
            String language = i % 11 == 0 && i > 0 ? "EN" : i % 7 == 0 && i > 0 ? "IT" : "SQ";
            Timestamp joined = Timestamp.from(at(card.joinedDay, LocalTime.of(10, 30)));
            Timestamp deletion = i == LEAVING
                    ? Timestamp.from(clock.instant().minus(Duration.ofDays(5))) : null;
            rows.add(new Object[]{card.id, name, email, language, codes.get(i), Tokens.random(18), i % 3 == 1, joined,
                    joined, joined, joined, joined, deletion});
        }
        jdbc.batchUpdate("""
                insert into customers (id, name, email, language, card_code, qr_token, marketing_opt_in,
                    marketing_changed_at, terms_accepted_at, age_confirmed_at, created_at, last_activity_at,
                    deletion_requested_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""", rows);
        return cards;
    }

    private void addVisits(List<Card> cards, List<UUID> staffIds, List<UUID> productIds, UUID registerId,
                           Random random) {
        Instant now = clock.instant();
        List<Object[]> rows = new ArrayList<>();
        for (int day = 0; day <= HISTORY_DAYS; day++) {
            int today = day;
            List<Card> members = cards.stream().filter(c -> c.joinedDay < today || c.joinedDay == 0).toList();
            DayOfWeek weekday = dateOf(day).getDayOfWeek();
            int busy = weekday == DayOfWeek.FRIDAY || weekday == DayOfWeek.SATURDAY ? 20 : 12;
            int count = Math.min(members.size(), busy + random.nextInt(6));
            List<LocalTime> times = random.ints(count, 11 * 60, 22 * 60).sorted()
                    .mapToObj(m -> LocalTime.of(m / 60, m % 60)).toList();
            for (LocalTime time : times) {
                Instant instant = at(day, time);
                if (instant.isAfter(now)) {
                    break;
                }
                Card card = pick(members, random);
                boolean reward = card.stamps == Customer.STAMPS_REQUIRED;
                card.stamps = reward ? 0 : card.stamps + 1;
                rows.add(new Object[]{UUID.randomUUID(), UUID.randomUUID(), card.id,
                        productIds.get((int) (Math.pow(random.nextDouble(), 1.6) * productIds.size())),
                        staffIds.get(random.nextInt(staffIds.size())), registerId, reward ? "REWARD" : "STAMP",
                        reward ? null : card.stamps, Timestamp.from(instant)});
            }
        }
        jdbc.batchUpdate("""
                insert into visits (id, request_id, customer_id, product_id, staff_id, register_id, kind,
                    stamp_number, created_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)""", rows);
        jdbc.batchUpdate("update customers set stamps = ? where id = ?",
                cards.stream().map(c -> new Object[]{c.stamps, c.id}).toList());
    }

    private static Card pick(List<Card> members, Random random) {
        double target = random.nextDouble() * members.stream().mapToDouble(c -> c.weight).sum();
        for (Card card : members) {
            target -= card.weight;
            if (target <= 0) {
                return card;
            }
        }
        return members.getLast();
    }

    private LocalDate dateOf(int day) {
        return LocalDate.now(clock.withZone(properties.zone())).minusDays((long) HISTORY_DAYS - day);
    }

    private Instant at(int day, LocalTime time) {
        return dateOf(day).atTime(time).atZone(properties.zone()).toInstant();
    }
}
