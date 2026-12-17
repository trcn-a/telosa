package ua.studyplanner.task.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TaskCompleted(
    UUID taskId,
    boolean subtask,
    Instant completedAt,
    UUID parentTaskId,
    LocalDate effectiveDue
) {}
