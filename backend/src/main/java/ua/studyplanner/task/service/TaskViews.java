package ua.studyplanner.task.service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.goal.service.GoalService;
import ua.studyplanner.session.dto.SessionRecord;
import ua.studyplanner.session.service.SessionService;
import ua.studyplanner.task.domain.Task;
import ua.studyplanner.task.dto.TaskView;
import ua.studyplanner.task.dto.TimeSummary;
import ua.studyplanner.task.repository.TaskRepository;

@Service
@Transactional(readOnly = true)
public class TaskViews {

    private final GoalService goals;
    private final TaskRepository tasks;
    private final SessionService sessions;
    private final TaskSessionView sessionView;

    public TaskViews(GoalService goals, TaskRepository tasks, SessionService sessions, TaskSessionView sessionView) {
        this.goals = goals;
        this.tasks = tasks;
        this.sessions = sessions;
        this.sessionView = sessionView;
    }

    public TaskView current(Task task) {
        return of(sessionView.hydrate(task), TimeSummary.of(sessions.actual(task.getId())));
    }

    public List<TaskView> current(List<Task> all, Collection<SessionRecord> actual) {
        Map<UUID, List<SessionRecord>> byTask = actual.stream().collect(Collectors.groupingBy(SessionRecord::taskId));
        all.forEach(sessionView::hydrate);
        return of(all, task -> TimeSummary.of(byTask.getOrDefault(task.getId(), List.of())));
    }

    public TaskView of(Task task, TimeSummary time) {
        var related = new ArrayList<Task>();
        related.add(task);
        if (task.getParentTaskId() != null) tasks.findById(task.getParentTaskId()).ifPresent(related::add);
        return TaskView.of(task, time).withGoalDueDate(goals.dueDatesFor(related).get(task.getId()));
    }

    public List<TaskView> of(List<Task> all, Function<Task, TimeSummary> time) {
        var dates = goals.dueDatesFor(all);
        return all
            .stream()
            .map(t -> TaskView.of(t, time.apply(t)).withGoalDueDate(dates.get(t.getId())))
            .toList();
    }
}
