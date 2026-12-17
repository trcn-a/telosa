package ua.studyplanner.goal.dto;

import jakarta.validation.constraints.NotNull;

public record AlignInput(@NotNull Mode mode) {
    public enum Mode { TASKS_TO_GOAL, GOAL_TO_TASKS }
}
