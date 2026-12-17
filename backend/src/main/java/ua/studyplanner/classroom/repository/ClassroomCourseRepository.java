package ua.studyplanner.classroom.repository;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.studyplanner.classroom.domain.ClassroomCourse;

public interface ClassroomCourseRepository extends JpaRepository<ClassroomCourse, UUID> {
    List<ClassroomCourse> findByUserIdOrderByNameAsc(UUID userId);
    Optional<ClassroomCourse> findByIdAndUserId(UUID id, UUID userId);
    void deleteByUserId(UUID userId);
    List<ClassroomCourse> findBySubjectId(UUID subjectId);
}
