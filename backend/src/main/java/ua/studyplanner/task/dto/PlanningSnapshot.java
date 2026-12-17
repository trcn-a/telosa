package ua.studyplanner.task.dto;

import java.util.List;

public record PlanningSnapshot(List<TaskView> tasks, List<TimeEntryView> timeEntries) {}
