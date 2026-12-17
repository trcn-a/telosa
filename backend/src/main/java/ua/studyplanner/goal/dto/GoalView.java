package ua.studyplanner.goal.dto;

import ua.studyplanner.goal.domain.GoalProgress;
import ua.studyplanner.goal.domain.LearningGoal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record GoalView(
        UUID id, UUID subjectId, String title, String description, LocalDate dueDate,
        boolean archived, Instant archivedAt, Instant createdAt, Instant updatedAt,
        int totalTasks, int doneTasks, int progressPercent, boolean achieved,
        int unallocatedMinutes,
        List<GoalConflict> conflicts) {
    public static GoalView of(LearningGoal g, GoalProgress progress, int unallocatedMinutes, List<GoalConflict> conflicts) {
        return new GoalView(g.getId(), g.getSubjectId(), g.getTitle(), g.getDescription(), g.getDueDate(),
                g.isArchived(), g.getArchivedAt(), g.getCreatedAt(), g.getUpdatedAt(),
                progress.total(), progress.done(), progress.percent(), progress.achieved(),
                unallocatedMinutes, conflicts);
    }
}
