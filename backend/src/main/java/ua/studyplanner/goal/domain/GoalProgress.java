package ua.studyplanner.goal.domain;

public record GoalProgress(int total, int done, int percent, boolean achieved) {
    public static GoalProgress of(int total, int done) {
        if (total < 0 || done < 0 || done > total) throw new IllegalArgumentException("Некоректна кількість завдань");
        int percent = total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
        return new GoalProgress(total, done, percent, total > 0 && done == total);
    }
}
