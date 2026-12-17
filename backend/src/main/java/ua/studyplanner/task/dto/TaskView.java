package ua.studyplanner.task.dto;

import java.time.*;
import java.util.UUID;
import ua.studyplanner.task.domain.*;

public record TaskView(
    UUID id,
    UUID subjectId,
    UUID parentTaskId,
    String title,
    String description,
    TaskStatus status,
    Priority priority,
    LocalDate dueDate,
    Integer estimatedMinutes,
    LocalDateTime scheduledStart,
    LocalDateTime scheduledEnd,
    int actualMinutes,
    Instant timerStartedAt,
    Instant createdAt,
    Instant updatedAt,
    PlanningTimeSource planningTimeSource,
    TaskType taskType,
    Difficulty difficulty,
    UUID goalId,
    LocalDate goalDueDate,
    String notes,
    TaskSource source,
    UUID classroomCourseId,
    String externalUrl,
    String externalState,
    String submissionState,
    boolean sourceAvailable,
    Instant characteristicsCapturedAt
) {
    public Integer planningMinutes(Integer prediction) {
        return planningTimeSource == PlanningTimeSource.USER_ESTIMATE
            ? estimatedMinutes
            : prediction != null
              ? prediction
              : estimatedMinutes;
    }

    public LocalDate effectiveDue() {
        return dueDate != null ? dueDate : goalDueDate;
    }

    public TaskView withGoalDueDate(LocalDate goalDueDate) {
        return new TaskView(
            id,
            subjectId,
            parentTaskId,
            title,
            description,
            status,
            priority,
            dueDate,
            estimatedMinutes,
            scheduledStart,
            scheduledEnd,
            actualMinutes,
            timerStartedAt,
            createdAt,
            updatedAt,
            planningTimeSource,
            taskType,
            difficulty,
            goalId,
            goalDueDate,
            notes,
            source,
            classroomCourseId,
            externalUrl,
            externalState,
            submissionState,
            sourceAvailable,
            characteristicsCapturedAt
        );
    }

    public static TaskView of(Task t, TimeSummary time) {
        return new TaskView(
            t.getId(),
            t.getSubjectId(),
            t.getParentTaskId(),
            t.getTitle(),
            t.getDescription(),
            t.getStatus(),
            t.getPriority(),
            t.getDueDate(),
            t.getEstimatedMinutes(),
            t.getScheduledStart(),
            t.getScheduledEnd(),
            time.minutes(),
            time.runningSince(),
            t.getCreatedAt(),
            t.getUpdatedAt(),
            t.getPlanningTimeSource(),
            t.getTaskType(),
            t.getDifficulty(),
            t.getGoalId(),
            null,
            t.getNotes(),
            t.getSource(),
            t.getClassroomCourseId(),
            t.getExternalUrl(),
            t.getExternalState(),
            t.getSubmissionState(),
            t.isSourceAvailable(),
            t.getCharacteristicsCapturedAt()
        );
    }
}
