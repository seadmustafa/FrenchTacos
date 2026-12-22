package al.frenchtacos.loyalty.privacy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AccessLogRepository extends JpaRepository<AccessLog, UUID> {

    @EntityGraph(attributePaths = "customer")
    List<AccessLog> findByOrderByCreatedAtDesc(Limit limit);

    @Modifying
    @Query("delete from AccessLog l where l.createdAt < :cutoff")
    void deleteOlderThan(Instant cutoff);
}
