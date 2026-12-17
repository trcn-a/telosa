package ua.studyplanner.gamification.dto;

import java.time.LocalDate;
import java.util.List;

public record GamificationView(
    long points,
    long level,
    long levelProgress,
    long nextLevelPoints,
    int completedTasks,
    int currentStreak,
    int longestStreak,
    boolean activeToday,
    List<Day> week,
    List<Achievement> achievements,
    int goalsAchieved
) {
    public GamificationView(
        long points,
        long level,
        long levelProgress,
        long nextLevelPoints,
        int completedTasks,
        int currentStreak,
        int longestStreak,
        boolean activeToday,
        List<Day> week,
        List<Achievement> achievements
    ) {
        this(
            points,
            level,
            levelProgress,
            nextLevelPoints,
            completedTasks,
            currentStreak,
            longestStreak,
            activeToday,
            week,
            achievements,
            0
        );
    }

    public record Day(LocalDate date, boolean active) {}

    public record Achievement(
        String id,
        String title,
        String description,
        int progress,
        int target,
        boolean unlocked
    ) {}
}
