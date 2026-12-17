package ua.studyplanner.recommendation.domain;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.recommendation")
public record RecommendationWeights(
    @DefaultValue("0.35") double urgency,
    @DefaultValue("0.20") double priority,
    @DefaultValue("0.15") double remaining,
    @DefaultValue("0.15") double window,
    @DefaultValue("0.15") double habit,
    @DefaultValue("3") int limit
) {
    public RecommendationWeights {
        if (
            urgency < 0 ||
            priority < 0 ||
            remaining < 0 ||
            window < 0 ||
            habit < 0 ||
            urgency + priority + remaining + window + habit <= 0
        ) throw new IllegalArgumentException("Ваги критеріїв мають бути невід'ємними з додатною сумою");
        if (limit < 1 || limit > 10) limit = 3;
    }

    public static RecommendationWeights defaults() {
        return new RecommendationWeights(0.35, 0.20, 0.15, 0.15, 0.15, 3);
    }

    public double sum() {
        return urgency + priority + remaining + window + habit;
    }
}
