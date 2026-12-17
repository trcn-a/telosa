package ua.studyplanner.recommendation.dto;

import java.time.Instant;
import java.util.List;

public record RecommendationReport(Instant at, int windowMinutes, boolean outsideStudyHours, List<Recommendation> items,
        List<Recommendation.Criterion> weights, String message) {}
