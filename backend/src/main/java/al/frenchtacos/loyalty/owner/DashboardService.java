package al.frenchtacos.loyalty.owner;

import al.frenchtacos.loyalty.config.AppProperties;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Agregimet janë SQL i drejtpërdrejtë: databaza numëron, aplikacioni nuk ngarkon mijëra vizita. */
@Service
@RequiredArgsConstructor
class DashboardService {

    private final JdbcClient jdbc;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Dashboard load(int days) {
        LocalDate today = LocalDate.now(clock.withZone(properties.zone()));
        LocalDate from = today.minusDays(days - 1L);
        Totals totals = totals(from, today);
        Totals previous = totals(from.minusDays(days), from.minusDays(1));
        return new Dashboard(from, today, totals, previous.visits(), daily(from, today), topProducts(from, today));
    }

    private Totals totals(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                        with period as (
                            select customer_id, kind from visits
                            where voided_at is null and created_at >= :start and created_at < :end
                        ), per_customer as (
                            select count(*) as n from period group by customer_id
                        )
                        select (select count(*) from period) as visits,
                               (select count(*) from per_customer) as customers,
                               (select count(*) from per_customer where n >= 2) as returning_customers,
                               (select count(*) from period where kind = 'REWARD') as rewards,
                               (select count(*) from customers
                                where created_at >= :start and created_at < :end) as new_customers
                        """)
                .param("start", startOf(from))
                .param("end", startOf(to.plusDays(1)))
                .query(Totals.class).single();
    }

    private List<DayCount> daily(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                        select d::date as day, count(v.id) as visits
                        from generate_series(cast(:from as date), cast(:to as date), interval '1 day') d
                        left join visits v
                            on (v.created_at at time zone :zone)::date = d::date
                            and v.voided_at is null
                            and v.created_at >= :start and v.created_at < :end
                        group by d order by d
                        """)
                .param("from", from)
                .param("to", to)
                .param("zone", properties.zone().getId())
                .param("start", startOf(from))
                .param("end", startOf(to.plusDays(1)))
                .query(DayCount.class).list();
    }

    private List<ProductCount> topProducts(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                        select p.name, count(*) as visits
                        from visits v join products p on p.id = v.product_id
                        where v.voided_at is null and v.created_at >= :start and v.created_at < :end
                        group by p.id, p.name order by visits desc, p.name limit 5
                        """)
                .param("start", startOf(from))
                .param("end", startOf(to.plusDays(1)))
                .query(ProductCount.class).list();
    }

    private OffsetDateTime startOf(LocalDate day) {
        return day.atStartOfDay(properties.zone()).toOffsetDateTime();
    }

    record Dashboard(LocalDate from, LocalDate to, Totals totals, long previousVisits, List<DayCount> daily,
                     List<ProductCount> topProducts) {
    }

    record Totals(long visits, long customers, long returningCustomers, long rewards, long newCustomers) {
    }

    record DayCount(LocalDate day, long visits) {
    }

    record ProductCount(String name, long visits) {
    }
}
