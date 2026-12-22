package al.frenchtacos.loyalty.staff;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface RegisterRepository extends JpaRepository<Register, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Register> findByPairingCodeHash(String hash);

    List<Register> findAllByOrderByName();
}
