package al.frenchtacos.loyalty.visit;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface VisitRepository extends JpaRepository<Visit, UUID> {

    Optional<Visit> findByRequestId(UUID requestId);

    @EntityGraph(attributePaths = {"product", "staff"})
    List<Visit> findByCustomerIdAndVoidedAtIsNullOrderByCreatedAtDesc(UUID customerId, Limit limit);

    @EntityGraph(attributePaths = {"product", "staff", "customer"})
    List<Visit> findByVoidedAtIsNullOrderByCreatedAtDesc(Limit limit);

    long countByCustomerIdAndVoidedAtIsNull(UUID customerId);

    long countByCustomerIdAndKindAndVoidedAtIsNull(UUID customerId, VisitKind kind);

    long countByRegisterIdAndKindAndVoidedAtIsNullAndCreatedAtGreaterThanEqual(
            UUID registerId, VisitKind kind, Instant since);

    @Modifying
    @Query("delete from Visit v where v.createdAt < :cutoff")
    int deleteOlderThan(Instant cutoff);
}
