package ua.studyplanner.planning.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ua.studyplanner.planning.domain.*;

public interface PlanningIssueRepository extends JpaRepository<PlanningIssue, UUID> {
    @Query(
        "select i from PlanningIssue i where i.taskId in (select t.id from Task t, Subject s where t.subjectId=s.id and s.userId=:user) order by i.title"
    )
    List<PlanningIssue> findOwned(@Param("user") UUID user);
}
