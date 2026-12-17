package ua.studyplanner.goal.dto;

import java.time.Instant;
import java.util.UUID;

public record GoalAchieved(UUID goalId, String title, Instant achievedAt, boolean onTime) {}
