package ua.studyplanner.recommendation.dto;

import java.util.List;
import java.util.UUID;

public record Recommendation(UUID taskId, String title, double score, boolean current, List<String> reasons, List<Criterion> criteria) {
    public record Criterion(String id, String label, double value, double weight) {}
}
