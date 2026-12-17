package ua.studyplanner.planning.dto;

import java.util.UUID;

public record Issue(UUID taskId, String title, String reason, int remainingMinutes) {}
