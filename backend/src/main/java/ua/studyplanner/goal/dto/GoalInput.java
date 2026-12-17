package ua.studyplanner.goal.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record GoalInput(
        @NotBlank @Size(max = 200) String title,
        @NotNull @Size(max = 5000) String description,
        LocalDate dueDate) {}
