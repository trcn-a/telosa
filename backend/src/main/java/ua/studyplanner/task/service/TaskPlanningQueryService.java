package ua.studyplanner.task.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.session.service.SessionService;
import ua.studyplanner.task.domain.Task;
import ua.studyplanner.task.dto.PlanningSnapshot;
import ua.studyplanner.task.dto.TimeEntryView;
import ua.studyplanner.task.repository.TaskRepository;

@Service
@Transactional(readOnly = true)
public class TaskPlanningQueryService {

    private final TaskRepository tasks;
    private final SessionService sessions;
    private final TaskViews views;

    public TaskPlanningQueryService(TaskRepository tasks, SessionService sessions, TaskViews views) {
        this.tasks = tasks;
        this.sessions = sessions;
        this.views = views;
    }

    public PlanningSnapshot snapshot() {
        var all = tasks.findAllOwned(CurrentUser.id());
        var times = sessions.actual(all.stream().map(Task::getId).toList());
        return new PlanningSnapshot(views.current(all, times), times.stream().map(TimeEntryView::of).toList());
    }
}
