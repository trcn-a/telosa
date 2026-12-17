package ua.studyplanner.analytics.dto;

import java.util.List;

public record Insight(String id, String title, String text, int sampleSize, int requiredSample, boolean enough, List<Row> rows) {
    public record Row(String label, String value, int samples) {}
}
