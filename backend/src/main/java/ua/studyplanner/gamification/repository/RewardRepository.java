package ua.studyplanner.gamification.repository;

import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ua.studyplanner.gamification.domain.*;

public interface RewardRepository extends JpaRepository<CompletionReward, UUID> {
    boolean existsByTaskIdAndKind(UUID taskId, String kind);
    boolean existsByGoalIdAndKind(UUID goalId, String kind);
    List<CompletionReward> findByUserId(UUID userId);

    @Query(
        "select coalesce(sum(r.points),0) from CompletionReward r where r.userId=:user and r.parentTaskId=:parent and r.kind='SUBTASK_COMPLETION'"
    )
    long subtaskPoints(@Param("user") UUID user, @Param("parent") UUID parent);

    @Query(
        "select coalesce(sum(r.points),0) from CompletionReward r where r.userId=:user and r.completedAt>=:from and r.completedAt<:to"
    )
    long pointsBetween(@Param("user") UUID user, @Param("from") Instant from, @Param("to") Instant to);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CompletionReward e set e.userId=:owner where e.userId=:legacy")
    int reassignOwner(@Param("owner") UUID owner, @Param("legacy") UUID legacy);
}
