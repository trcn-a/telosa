package ua.studyplanner.planning.dto;
import java.time.LocalDate;
import java.util.UUID;

public record TaskCushion(UUID taskId, String title, LocalDate due, int remainingMinutes, int availableMinutes,
        int cushionMinutes, String level) {}
