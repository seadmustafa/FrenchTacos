package al.frenchtacos.loyalty.staff;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StaffRepository extends JpaRepository<Staff, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Staff s where s.id = :id and s.active")
    Optional<Staff> findActiveForUpdate(UUID id);

    List<Staff> findByActiveTrueOrderByName();

    List<Staff> findAllByOrderByActiveDescNameAsc();
}
