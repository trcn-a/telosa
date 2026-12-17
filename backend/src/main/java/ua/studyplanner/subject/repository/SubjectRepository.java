package ua.studyplanner.subject.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.studyplanner.subject.domain.Subject;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    List<Subject> findByUserIdOrderByCreatedAtAsc(UUID userId);

    boolean existsByIdAndUserId(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Subject s where s.id = :id and s.userId = :userId")
    Optional<Subject> findLockedByIdAndUserId(UUID id, UUID userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Subject s set s.userId = :owner where s.userId = :legacy")
    int reassignOwner(@Param("owner") UUID owner, @Param("legacy") UUID legacy);
}
