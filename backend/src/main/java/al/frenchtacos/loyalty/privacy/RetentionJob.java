package al.frenchtacos.loyalty.privacy;

import al.frenchtacos.loyalty.config.AppProperties;
import al.frenchtacos.loyalty.customer.CustomerRepository;
import al.frenchtacos.loyalty.customer.LoginCodeRepository;
import al.frenchtacos.loyalty.privacy.AccessLog.Action;
import al.frenchtacos.loyalty.session.SessionService;
import al.frenchtacos.loyalty.visit.VisitRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Mban premtimet e privatësisë edhe kur askush nuk e hap panelin. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RetentionJob {

    private static final int RETENTION_MONTHS = 24;

    private final CustomerRepository customers;
    private final LoginCodeRepository codes;
    private final VisitRepository visits;
    private final AccessLogRepository accessLog;
    private final ErasureService erasure;
    private final SessionService sessions;
    private final AppProperties properties;
    private final Clock clock;

    @Scheduled(cron = "${app.cleanup-cron}", zone = "${app.zone}")
    @Transactional
    public void run() {
        Instant now = clock.instant();
        Instant retention = ZonedDateTime.ofInstant(now, properties.zone()).minusMonths(RETENTION_MONTHS).toInstant();

        // Puna ecën një herë në ditë, ndaj fshihet çdo gjë që do të kalonte afatin para nisjes së ardhshme.
        Instant dueBeforeNextRun = now.plus(Duration.ofDays(1)).minus(ErasureService.DEADLINE);
        erase(customers.findDueForErasure(dueBeforeNextRun), Action.ERASED_OVERDUE, now);
        erase(customers.findInactiveSince(retention), Action.ERASED_INACTIVE, now);
        int deletedVisits = visits.deleteOlderThan(retention);
        accessLog.deleteOlderThan(retention);
        codes.deleteOlderThan(now.minus(Duration.ofDays(1)));
        sessions.purgeExpired();
        log.info("Pastrimi ditor mbaroi, {} vizita të vjetra u fshinë", deletedVisits);
    }

    private void erase(List<UUID> ids, Action action, Instant now) {
        if (ids.isEmpty()) {
            return;
        }
        ids.forEach(erasure::erase);
        accessLog.save(AccessLog.builder()
                .actor(AccessLog.SYSTEM).action(action).amount(ids.size()).createdAt(now).build());
    }
}
