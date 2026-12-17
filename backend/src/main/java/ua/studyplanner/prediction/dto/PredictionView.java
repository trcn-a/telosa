package ua.studyplanner.prediction.dto;

import java.util.UUID;
import ua.studyplanner.prediction.domain.PredictionMethod;

public record PredictionView(
    UUID taskId,
    int minutes,
    int lowMinutes,
    int highMinutes,
    PredictionMethod method,
    int samples
) {}
