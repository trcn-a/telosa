package ua.studyplanner.goal.repository;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.studyplanner.goal.domain.LearningGoal;

public interface GoalRepository extends JpaRepository<LearningGoal, UUID> {
    @Query(
        "select g from LearningGoal g where g.subjectId in (select s.id from Subject s where s.userId=:userId) order by g.createdAt asc"
    )
    List<LearningGoal> findAllOwned(@Param("userId") UUID userId);

    @Query(
        "select g from LearningGoal g where g.subjectId=:subjectId and g.subjectId in (select s.id from Subject s where s.userId=:userId) order by g.createdAt asc"
    )
    List<LearningGoal> findOwnedBySubject(@Param("subjectId") UUID subjectId, @Param("userId") UUID userId);

    @Query(
        "select g from LearningGoal g where g.id=:id and g.subjectId in (select s.id from Subject s where s.userId=:userId)"
    )
    Optional<LearningGoal> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    @Modifying(flushAutomatically = true)
    @Query(value = "delete from learning_goals where subject_id = :subjectId", nativeQuery = true)
    int deleteBySubject(@Param("subjectId") UUID subjectId);
}
