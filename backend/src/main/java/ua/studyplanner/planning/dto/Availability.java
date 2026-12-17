package ua.studyplanner.planning.dto;

import jakarta.validation.constraints.*;
import java.time.LocalTime;

public record Availability(@Min(1) @Max(7) int dayOfWeek, @NotNull LocalTime start, @NotNull LocalTime end) {}
