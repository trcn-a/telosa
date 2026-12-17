package ua.studyplanner.task.dto;

import jakarta.validation.constraints.NotNull;
import ua.studyplanner.task.domain.TaskStatus;

public record StatusInput(@NotNull TaskStatus status) {}
