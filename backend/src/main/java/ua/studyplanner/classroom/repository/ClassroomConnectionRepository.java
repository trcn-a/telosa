package ua.studyplanner.classroom.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.studyplanner.classroom.domain.ClassroomConnection;

public interface ClassroomConnectionRepository extends JpaRepository<ClassroomConnection, UUID> {}
