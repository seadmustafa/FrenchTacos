package al.frenchtacos.loyalty.session;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface SessionRepository extends JpaRepository<Session, UUID> {

    Optional<Session> findByTokenHashAndKind(String tokenHash, SessionKind kind);

    @Modifying
    @Query("delete from Session s where s.tokenHash = :tokenHash")
    void deleteByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from Session s where s.kind = :kind and s.subjectId = :subjectId")
    void deleteBySubject(SessionKind kind, UUID subjectId);

    @Modifying
    @Query("delete from Session s where s.registerId = :registerId")
    void deleteByRegister(UUID registerId);

    @Modifying
    @Query("delete from Session s where s.expiresAt < :now")
    void deleteExpired(Instant now);
}
