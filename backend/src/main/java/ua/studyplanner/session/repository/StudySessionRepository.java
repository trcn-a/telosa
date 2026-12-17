package ua.studyplanner.session.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ua.studyplanner.session.domain.SessionStatus;
import ua.studyplanner.session.domain.StudySession;

public interface StudySessionRepository extends JpaRepository<StudySession, UUID> {
    String OWNED =
        "s.taskId in (select t.id from Task t where t.subjectId in (select d.id from Subject d where d.userId=:userId))";
    String ACTUAL =
        "s.status in (ua.studyplanner.session.domain.SessionStatus.RUNNING,ua.studyplanner.session.domain.SessionStatus.COMPLETED)";

    @Query("select s from StudySession s where " + OWNED + " and s.status=:status order by s.startedAt asc")
    List<StudySession> findByUserIdAndStatusOrderByStartedAtAsc(UUID userId, SessionStatus status);

    @Query("select s from StudySession s where " + OWNED + " and s.status in :status order by s.startedAt asc")
    List<StudySession> findByUserIdAndStatusInOrderByStartedAtAsc(UUID userId, Collection<SessionStatus> status);

    @Query(
        "select s from StudySession s where s.taskId in :taskIds and " +
            OWNED +
            " and " +
            ACTUAL +
            " order by s.startedAt desc"
    )
    List<StudySession> findOwnedActual(@Param("taskIds") Collection<UUID> taskIds, @Param("userId") UUID userId);

    @Query(
        "select s from StudySession s where s.taskId=:taskId and " +
            OWNED +
            " and s.status=ua.studyplanner.session.domain.SessionStatus.PLANNED order by s.startedAt,s.id"
    )
    List<StudySession> planned(@Param("taskId") UUID taskId, @Param("userId") UUID userId);

    @Query("select s from StudySession s where s.id=:id and " + OWNED)
    Optional<StudySession> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("select s from StudySession s where " + OWNED + " order by s.startedAt asc")
    List<StudySession> findByUserIdOrderByStartedAtAsc(UUID userId);

    @Query("select (count(s)>0) from StudySession s where " + OWNED + " and s.status=:status")
    boolean existsByUserIdAndStatus(UUID userId, SessionStatus status);

    @Query(
        "select (count(t)>0) from Task t where t.id=:taskId and t.subjectId in (select d.id from Subject d where d.userId=:userId)"
    )
    boolean ownsTask(UUID taskId, UUID userId);
}
