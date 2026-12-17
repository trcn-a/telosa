package ua.studyplanner.gamification.domain;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.rewards")
public record RewardRules(
        @DefaultValue("10") int taskPoints,
        @DefaultValue("5") int subtaskPoints,
        @DefaultValue("3") int onTimeBonus,
        @DefaultValue("25") int goalPoints,
        @DefaultValue("10") int goalOnTimeBonus,
        @DefaultValue("15") int subtaskPointsPerParent,
        @DefaultValue("100") int dailyLimit) {
    public RewardRules {
        for (int value : new int[] {taskPoints, subtaskPoints, onTimeBonus, goalPoints, goalOnTimeBonus, subtaskPointsPerParent, dailyLimit})
            if (value < 0) throw new IllegalArgumentException("Параметри app.rewards не можуть бути від'ємними");
    }

    public static RewardRules defaults() {
        return new RewardRules(10, 5, 3, 25, 10, 15, 100);
    }
}
