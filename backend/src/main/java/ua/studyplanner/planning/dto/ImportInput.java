package ua.studyplanner.planning.dto;

import jakarta.validation.constraints.*;

public record ImportInput(@NotBlank @Size(max = 1000000) String content) {}
