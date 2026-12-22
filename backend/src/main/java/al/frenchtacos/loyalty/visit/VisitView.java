package al.frenchtacos.loyalty.visit;

import java.time.Instant;

/** @param stampNumber {@code null} për porosinë falas dhe për porositë kur karta ishte plot */
public record VisitView(String productName, VisitKind kind, Short stampNumber, Instant createdAt) {

    public static VisitView of(Visit visit) {
        return new VisitView(visit.getProduct().getName(), visit.getKind(), visit.getStampNumber(), visit.getCreatedAt());
    }
}
