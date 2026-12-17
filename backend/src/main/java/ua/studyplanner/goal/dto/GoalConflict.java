package ua.studyplanner.goal.dto;

import java.time.LocalDate;
import java.util.UUID;

public record GoalConflict(UUID taskId, String title, LocalDate taskDueDate, LocalDate goalDueDate, boolean imported) {}
