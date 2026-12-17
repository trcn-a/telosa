package ua.studyplanner.task.service;

import java.time.Instant;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.common.time.UserTime;
import ua.studyplanner.goal.service.GoalService;
import ua.studyplanner.session.dto.SessionRecord;
import ua.studyplanner.session.service.SessionService;
import ua.studyplanner.subject.dto.SubjectDeleting;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.Task;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.dto.TaskCompleted;
import ua.studyplanner.task.dto.TaskInput;
import ua.studyplanner.task.dto.TaskSample;
import ua.studyplanner.task.dto.TaskView;
import ua.studyplanner.task.dto.TimeSummary;
import ua.studyplanner.task.repository.TaskRepository;

@Service
@Transactional
public class TaskService {

    private final TaskRepository tasks;
    private final SubjectService subjects;
    private final SessionService sessions;
    private final GoalService goals;
    private final TaskViews views;
    private final UserTime userTime;
    private final ApplicationEventPublisher events;

    public TaskService(
        TaskRepository tasks,
        SubjectService subjects,
        SessionService sessions,
        GoalService goals,
        TaskViews views,
        UserTime userTime,
        ApplicationEventPublisher events
    ) {
        this.tasks = tasks;
        this.subjects = subjects;
        this.sessions = sessions;
        this.goals = goals;
        this.views = views;
        this.userTime = userTime;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<TaskView> tasks(UUID subjectId) {
        subjects.requireExists(subjectId);
        List<Task> found = tasks.findBySubjectIdOrderByCreatedAtAsc(subjectId);
        return views.current(found, sessions.actual(ids(found)));
    }

    @Transactional(readOnly = true)
    public List<TaskSample> samples() {
        List<Task> all = tasks.findAllOwned(CurrentUser.id());
        Map<UUID, List<SessionRecord>> entries = new HashMap<>();
        for (SessionRecord entry : sessions.actual(ids(all)))
            entries.computeIfAbsent(entry.taskId(), id -> new ArrayList<>()).add(entry);
        Map<UUID, Integer> subtaskCounts = new HashMap<>();
        for (Task task : all) {
            if (task.getParentTaskId() != null) {
                subtaskCounts.merge(task.getParentTaskId(), 1, Integer::sum);
            }
        }
        return all
            .stream()
            .filter(task -> task.getStatus() != TaskStatus.DONE || task.hasPredictionSnapshot())
            .map(task ->
                TaskSample.of(
                    task,
                    subtaskCounts.getOrDefault(task.getId(), 0),
                    TimeSummary.of(entries.getOrDefault(task.getId(), List.of())).minutes()
                )
            )
            .toList();
    }

    @Transactional(readOnly = true)
    public TaskSample previewSample(UUID subjectId, UUID taskId, UUID parentId, TaskInput input) {
        subjects.requireExists(subjectId);
        if (taskId != null) {
            Task existing = requireTask(taskId);
            if (!existing.getSubjectId().equals(subjectId)) throw new BusinessRuleException(
                "Дисципліна завдання не збігається"
            );
            parentId = existing.getParentTaskId();
        } else if (parentId != null) {
            validateParent(subjectId, parentId);
        }
        return new TaskSample(
            taskId == null ? UUID.randomUUID() : taskId,
            subjectId,
            parentId != null,
            0,
            input.priority(),
            TaskStatus.TODO,
            input.estimatedMinutes(),
            0,
            null,
            null,
            input.taskType(),
            input.difficulty()
        );
    }

    public TaskView createTask(UUID subjectId, UUID parentId, TaskInput input) {
        subjects.lockForTaskChange(subjectId);
        validateSchedule(input);
        if (parentId != null) {
            validateParent(subjectId, parentId);
        }
        UUID goalId = resolveGoal(subjectId, parentId, input.goalId());
        Task task = new Task(
            subjectId,
            parentId,
            input.title(),
            input.description(),
            input.status(),
            input.priority(),
            input.dueDate(),
            input.estimatedMinutes(),
            input.taskType(),
            input.difficulty()
        );
        task.setPlanningTimeSource(input.planningTimeSource());
        task.setNotes(input.notes());
        if (goalId != null) task.assignGoal(goalId);
        tasks.saveAndFlush(task);
        saveManualPlan(task, input);
        rewardCompletion(task);
        goals.recheck(goalId);
        return views.current(task);
    }

    public TaskView updateTask(UUID id, TaskInput input) {
        Task task = requireTask(id);
        subjects.lockForTaskChange(task.getSubjectId());
        validateSchedule(input);
        UUID previousGoal = task.getGoalId();
        UUID goalId =
            task.getParentTaskId() == null && Objects.equals(previousGoal, input.goalId())
                ? previousGoal
                : resolveGoal(task.getSubjectId(), task.getParentTaskId(), input.goalId());
        task.setCharacteristics(input.taskType(), input.difficulty());
        task.update(
            task.isImported() ? task.getTitle() : input.title(),
            task.isImported() ? task.getDescription() : input.description(),
            input.status(),
            input.priority(),
            task.isImported() ? task.getDueDate() : input.dueDate(),
            input.estimatedMinutes()
        );
        task.setPlanningTimeSource(input.planningTimeSource());
        if (input.notes() != null) task.setNotes(input.notes());
        if (!Objects.equals(previousGoal, goalId)) task.assignGoal(goalId);
        saveManualPlan(task, input);
        stopTimerIfDone(task);
        rewardCompletion(task);
        goals.recheck(goalId);
        if (!Objects.equals(previousGoal, goalId)) goals.recheck(previousGoal);
        return views.current(task);
    }

    public TaskView updateStatus(UUID id, TaskStatus status) {
        Task task = requireTask(id);
        subjects.lockForTaskChange(task.getSubjectId());
        task.changeStatus(status);
        stopTimerIfDone(task);
        rewardCompletion(task);
        goals.recheck(task.getGoalId());
        return views.current(task);
    }

    public void deleteTask(UUID id) {
        Task task = requireTask(id);
        subjects.lockForTaskChange(task.getSubjectId());
        UUID goalId = task.getGoalId();
        tasks.deleteAll(tasks.findByParentTaskId(id));
        tasks.flush();
        tasks.delete(task);
        tasks.flush();
        goals.recheck(goalId);
    }

    @EventListener
    @Order(1)
    public void deleteSubjectTasks(SubjectDeleting event) {
        tasks.deleteBySubject(event.subjectId());
    }

    public TaskView captureCharacteristics(UUID id) {
        Task task = requireTask(id);
        subjects.lockForTaskChange(task.getSubjectId());
        if (task.getCharacteristicsCapturedAt() != null) throw new BusinessRuleException(
            "Початкові характеристики вже зафіксовано"
        );
        if (!sessions.actual(id).isEmpty()) throw new BusinessRuleException(
            "Роботу над завданням уже розпочато: початкові характеристики не фіксуються заднім числом"
        );
        task.captureCharacteristics();
        return views.current(task);
    }

    private UUID resolveGoal(UUID subjectId, UUID parentId, UUID goalId) {
        if (goalId == null) return null;
        if (parentId != null) throw new BusinessRuleException(
            "Підзавдання належить до цілі через батьківське завдання"
        );
        goals.requireForTask(goalId, subjectId);
        return goalId;
    }

    private void saveManualPlan(Task task, TaskInput input) {
        task.schedule(input.scheduledStart(), input.scheduledEnd());
        sessions.saveManualPlan(
            task.getId(),
            task.getStatus() == TaskStatus.DONE,
            input.scheduledStart(),
            input.scheduledEnd()
        );
    }

    private void rewardCompletion(Task task) {
        if (task.getStatus() == TaskStatus.DONE) events.publishEvent(
            new TaskCompleted(
                task.getId(),
                task.getParentTaskId() != null,
                Instant.now(),
                task.getParentTaskId(),
                views.of(task, TimeSummary.EMPTY).effectiveDue()
            )
        );
    }

    private Task requireTask(UUID id) {
        return tasks.requireOwned(id, CurrentUser.id());
    }

    private static List<UUID> ids(List<Task> found) {
        return found.stream().map(Task::getId).toList();
    }

    private void stopTimerIfDone(Task task) {
        if (task.getStatus() == TaskStatus.DONE) sessions.finishTask(task.getId());
    }

    private void validateParent(UUID subjectId, UUID parentId) {
        Task parent = requireTask(parentId);
        if (!parent.getSubjectId().equals(subjectId)) {
            throw new BusinessRuleException("Підзадача має належати до предмета батьківської задачі");
        }
        if (parent.getParentTaskId() != null) {
            throw new BusinessRuleException("Підтримується один рівень підзадач");
        }
    }

    private void validateSchedule(TaskInput input) {
        if (!input.isPlanningTimeValid()) throw new BusinessRuleException(
            "Для планування за власною оцінкою вкажіть тривалість"
        );
        if (!input.isScheduleValid()) throw new BusinessRuleException(
            "Вкажіть початок і завершення в межах одного дня"
        );
        userTime.store(input.scheduledStart());
        userTime.store(input.scheduledEnd());
    }
}
