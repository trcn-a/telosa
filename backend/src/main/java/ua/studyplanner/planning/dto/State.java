package ua.studyplanner.planning.dto;

import java.util.List;

public record State(
    Settings settings,
    List<Block> sessions,
    List<Block> externalEvents,
    List<Issue> issues,
    HabitSummary habits,
    List<TaskCushion> cushions
) {}
