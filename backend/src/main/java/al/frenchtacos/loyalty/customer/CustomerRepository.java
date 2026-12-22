package al.frenchtacos.loyalty.customer;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    /** Bllokon rreshtin që dy arka të mos ndryshojnë njëkohësisht të njëjtën kartë. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findForUpdate(UUID id);

    /** Emailet ruhen gjithmonë me shkronja të vogla. */
    Optional<Customer> findByEmail(String email);

    Optional<Customer> findByCardCode(String cardCode);

    Optional<Customer> findByQrToken(String qrToken);

    boolean existsByCardCode(String cardCode);

    List<Customer> findByDeletionRequestedAtIsNotNullAndErasedAtIsNullOrderByDeletionRequestedAt();

    @Query("select c.id from Customer c where c.erasedAt is null and c.deletionRequestedAt <= :cutoff")
    List<UUID> findDueForErasure(Instant cutoff);

    @Query("select c.id from Customer c where c.erasedAt is null and c.lastActivityAt < :cutoff")
    List<UUID> findInactiveSince(Instant cutoff);
}
