package ua.studyplanner.task.repository;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.task.domain.Task;

public interface TaskRepository extends JpaRepository<Task, UUID> {
    @Query("select t from Task t where t.subjectId in (select s.id from Subject s where s.userId=:userId)")
    List<Task> findAllOwned(UUID userId);

    @Query("select t from Task t where t.id=:id and t.subjectId in (select s.id from Subject s where s.userId=:userId)")
    Optional<Task> findOwned(UUID id, UUID userId);

    default Task requireOwned(UUID id, UUID userId) {
        return findOwned(id, userId).orElseThrow(() -> new ResourceNotFoundException("Задачу не знайдено"));
    }

    List<Task> findBySubjectIdOrderByCreatedAtAsc(UUID subjectId);

    List<Task> findByParentTaskId(UUID parentTaskId);

    List<Task> findByGoalId(UUID goalId);

    List<Task> findByGoalIdIn(Collection<UUID> goalIds);

    List<Task> findByParentTaskIdIn(Collection<UUID> parentIds);

    @Query("select t from Task t where t.classroomCourseId in :courseIds")
    List<Task> findByCourses(Collection<UUID> courseIds);

    @Query("select t from Task t where t.classroomCourseId=:courseId and t.externalId in :externalIds")
    List<Task> findImported(UUID courseId, Collection<String> externalIds);

    @Modifying(flushAutomatically = true)
    @Query(value = "delete from tasks where subject_id = :subjectId", nativeQuery = true)
    int deleteBySubject(@Param("subjectId") UUID subjectId);
}
