package ua.studyplanner.gamification.domain;

import java.time.LocalDate;

public final class RewardPolicy {
    private RewardPolicy() {}

    public static final String TASK_COMPLETION = "TASK_COMPLETION";
    public static final String SUBTASK_COMPLETION = "SUBTASK_COMPLETION";
    public static final String ON_TIME_BONUS = "ON_TIME_BONUS";
    public static final String GOAL_ACHIEVEMENT = "GOAL_ACHIEVEMENT";
    public static final String GOAL_ON_TIME_BONUS = "GOAL_ON_TIME_BONUS";

    public record Decision(int points, String basis) {}

    public static boolean isCompletion(String kind) {
        return TASK_COMPLETION.equals(kind) || SUBTASK_COMPLETION.equals(kind);
    }

    public static Decision completion(RewardRules rules, boolean subtask, int subtaskPointsForParent, int pointsToday) {
        int wanted = subtask ? rules.subtaskPoints() : rules.taskPoints();
        String basis = subtask ? "Завершення підзавдання" : "Завершення завдання";
        if (subtask) {
            int room = Math.max(0, rules.subtaskPointsPerParent() - subtaskPointsForParent);
            if (room < wanted) { wanted = room; basis += " (обмежено лімітом балів за підзавдання)"; }
        }
        return daily(rules, wanted, pointsToday, basis);
    }

    public static Decision onTimeBonus(RewardRules rules, int pointsToday) {
        return daily(rules, rules.onTimeBonus(), pointsToday, "Бонус за вчасність: завершено не пізніше дедлайну");
    }

    public static Decision goalAchievement(RewardRules rules, int pointsToday) {
        return daily(rules, rules.goalPoints(), pointsToday, "Одноразова винагорода за досягнення цілі");
    }

    public static Decision goalOnTimeBonus(RewardRules rules, int pointsToday) {
        return daily(rules, rules.goalOnTimeBonus(), pointsToday, "Одноразовий бонус: ціль досягнуто не пізніше дедлайну");
    }

    public static boolean onTime(LocalDate completedDay, LocalDate due) {
        return due != null && completedDay != null && !completedDay.isAfter(due);
    }

    private static Decision daily(RewardRules rules, int wanted, int pointsToday, String basis) {
        int room = Math.max(0, rules.dailyLimit() - pointsToday);
        if (room < wanted) return new Decision(room, basis + " (обмежено денним лімітом)");
        return new Decision(wanted, basis);
    }
}
