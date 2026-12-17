package ua.studyplanner.task.service;

import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.session.service.SessionService;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.*;
import ua.studyplanner.task.dto.*;
import ua.studyplanner.task.repository.TaskRepository;

@Service
@Transactional
public class TimeTrackingService {

    private final TaskRepository tasks;
    private final SubjectService subjects;
    private final SessionService sessions;
    private final TaskViews views;

    public TimeTrackingService(
        TaskRepository tasks,
        SubjectService subjects,
        SessionService sessions,
        TaskViews views
    ) {
        this.tasks = tasks;
        this.subjects = subjects;
        this.sessions = sessions;
        this.views = views;
    }

    @Transactional(readOnly = true)
    public List<TimeEntryView> entries(UUID taskId) {
        requireTask(taskId);
        return sessions.actual(taskId).stream().map(TimeEntryView::of).toList();
    }

    public TaskView startTimer(UUID taskId) {
        var task = requireTask(taskId);
        subjects.lockForTaskChange(task.getSubjectId());
        if (task.getStatus() == TaskStatus.DONE) throw new BusinessRuleException(
            "Таймер не можна запустити для виконаної задачі"
        );
        captureBeforeWork(task);
        sessions.start(taskId, Instant.now());
        if (task.getStatus() == TaskStatus.TODO) task.changeStatus(TaskStatus.IN_PROGRESS);
        return views.current(task);
    }

    public TaskView stopTimer(UUID taskId) {
        var task = requireTask(taskId);
        subjects.lockForTaskChange(task.getSubjectId());
        sessions.stop(taskId, Instant.now());
        task.predictionDataChanged();
        return views.current(task);
    }

    public TaskView logManual(UUID taskId, ManualTimeInput input) {
        var task = requireTask(taskId);
        subjects.lockForTaskChange(task.getSubjectId());
        captureBeforeWork(task);
        sessions.manual(taskId, input.date(), input.minutes());
        task.predictionDataChanged();
        return views.current(task);
    }

    public TaskView deleteEntry(UUID entryId) {
        var taskId = sessions.deleteActual(entryId);
        var task = requireTask(taskId);
        task.predictionDataChanged();
        return views.current(task);
    }

    private Task requireTask(UUID id) {
        return tasks.requireOwned(id, CurrentUser.id());
    }

    private void captureBeforeWork(Task task) {
        if (
            task.getCharacteristicsCapturedAt() == null && sessions.actual(task.getId()).isEmpty()
        ) task.captureCharacteristics();
    }
}
