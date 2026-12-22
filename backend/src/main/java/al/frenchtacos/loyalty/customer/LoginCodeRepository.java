package al.frenchtacos.loyalty.customer;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface LoginCodeRepository extends JpaRepository<LoginCode, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from LoginCode c where c.id = :id")
    Optional<LoginCode> findForUpdate(UUID id);

    List<LoginCode> findByEmailAndCreatedAtAfterOrderByCreatedAtDesc(String email, Instant after);

    @Modifying
    @Query("delete from LoginCode c where c.email = :email")
    void deleteByEmail(String email);

    @Modifying
    @Query("delete from LoginCode c where c.createdAt < :cutoff")
    void deleteOlderThan(Instant cutoff);
}
