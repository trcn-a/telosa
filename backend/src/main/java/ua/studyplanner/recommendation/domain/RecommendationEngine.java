package ua.studyplanner.recommendation.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import ua.studyplanner.recommendation.dto.Recommendation;
import ua.studyplanner.recommendation.dto.Recommendation.Criterion;

public final class RecommendationEngine {

    private RecommendationEngine() {}

    public static final int DEFAULT_SESSION_MINUTES = 60;
    private static final int REMAINING_CAP = 240;

    public record Candidate(
        UUID taskId,
        String title,
        int priority,
        LocalDate due,
        int remainingMinutes,
        Double habit
    ) {}

    public record CurrentSession(UUID taskId, String label) {}

    public static List<Recommendation> recommend(
        LocalDate today,
        int windowMinutes,
        boolean outsideStudyHours,
        CurrentSession current,
        List<Candidate> candidates,
        RecommendationWeights w,
        int sessionMinutes
    ) {
        var scored = new ArrayList<Recommendation>();
        for (var c : candidates) {
            double urgency = urgency(today, c.due());
            double priority = (c.priority() + 1) / 3.0;
            double remaining = Math.min(1.0, c.remainingMinutes() / (double) REMAINING_CAP);
            double window = fit(windowMinutes, Math.min(c.remainingMinutes(), sessionMinutes));
            double habit = c.habit() == null ? 0.5 : Math.max(0, Math.min(1, c.habit()));
            double sum = w.sum();
            double total =
                (w.urgency() * urgency +
                    w.priority() * priority +
                    w.remaining() * remaining +
                    w.window() * window +
                    w.habit() * habit) /
                sum;
            var criteria = List.of(
                new Criterion("urgency", "Терміновість", round(urgency), round(w.urgency() / sum)),
                new Criterion("priority", "Пріоритет", round(priority), round(w.priority() / sum)),
                new Criterion("remaining", "Залишок роботи", round(remaining), round(w.remaining() / sum)),
                new Criterion("window", "Вікно часу", round(window), round(w.window() / sum)),
                new Criterion("habit", "Звичні години", round(habit), round(w.habit() / sum))
            );
            scored.add(
                new Recommendation(
                    c.taskId(),
                    c.title(),
                    round(total),
                    false,
                    reasons(today, c, windowMinutes, outsideStudyHours, sessionMinutes),
                    criteria
                )
            );
        }
        scored.sort(
            Comparator.comparingDouble(Recommendation::score)
                .reversed()
                .thenComparing(r -> r.taskId().toString())
        );
        var result = new ArrayList<Recommendation>();
        if (current != null) {
            var own = scored
                .stream()
                .filter(r -> r.taskId().equals(current.taskId()))
                .findFirst();
            var reasons = new ArrayList<String>();
            reasons.add(current.label());
            own.ifPresent(r -> reasons.addAll(r.reasons()));
            result.add(
                new Recommendation(
                    current.taskId(),
                    own.map(Recommendation::title).orElse(current.label()),
                    own.map(Recommendation::score).orElse(1.0),
                    true,
                    reasons,
                    own.map(Recommendation::criteria).orElse(List.of())
                )
            );
            scored.removeIf(r -> r.taskId().equals(current.taskId()));
        }
        for (var r : scored) {
            if (result.size() >= w.limit()) break;
            result.add(r);
        }
        return result;
    }

    static double urgency(LocalDate today, LocalDate due) {
        if (due == null) return 0.1;
        long days = ChronoUnit.DAYS.between(today, due);
        return days <= 0 ? 1.0 : 1.0 / (1 + days);
    }

    static double fit(int window, int needed) {
        if (needed <= 0) return 1.0;
        if (window <= 0) return 0.0;
        return Math.min(1.0, window / (double) needed);
    }

    private static List<String> reasons(LocalDate today, Candidate c, int window, boolean outside, int session) {
        var r = new ArrayList<String>();
        if (c.due() == null) r.add("Дедлайну немає");
        else {
            long days = ChronoUnit.DAYS.between(today, c.due());
            if (days < 0) r.add("Прострочено на " + -days + " дн.");
            else if (days == 0) r.add("Дедлайн сьогодні");
            else r.add("До дедлайну " + days + " дн.");
        }
        r.add(
            switch (c.priority()) {
                case 2 -> "Високий пріоритет";
                case 1 -> "Середній пріоритет";
                default -> "Низький пріоритет";
            }
        );
        r.add("Залишилось близько " + c.remainingMinutes() + " хв");
        int needed = Math.min(c.remainingMinutes(), session);
        r.add(
            window >= needed
                ? "Вікно " + window + " хв вистачає для сесії" + (outside ? " (поза звичним навчальним часом)" : "")
                : "Вікно " + window + " хв коротше за сесію " + needed + " хв"
        );
        if (c.habit() != null && c.habit() >= 0.7) r.add("Збігається зі звичними годинами навчання");
        return r;
    }

    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }
}
