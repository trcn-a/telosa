package ua.studyplanner.planning.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record Block(UUID id, UUID taskId, String title, LocalDateTime start, LocalDateTime end, String source) {}
