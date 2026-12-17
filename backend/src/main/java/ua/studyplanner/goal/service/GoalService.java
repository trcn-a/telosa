package ua.studyplanner.goal.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.common.time.UserTime;
import ua.studyplanner.goal.domain.GoalProgress;
import ua.studyplanner.goal.domain.LearningGoal;
import ua.studyplanner.goal.dto.*;
import ua.studyplanner.goal.repository.GoalRepository;
import ua.studyplanner.planning.dto.Issue;
import ua.studyplanner.planning.service.PlanningDataService;
import ua.studyplanner.subject.dto.SubjectDeleting;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.Task;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.repository.TaskRepository;

@Service
@Transactional
public class GoalService {

    private final GoalRepository goals;
    private final TaskRepository tasks;
    private final SubjectService subjects;
    private final PlanningDataService planning;
    private final ApplicationEventPublisher events;
    private final UserTime userTime;

    public GoalService(
        GoalRepository goals,
        TaskRepository tasks,
        SubjectService subjects,
        PlanningDataService planning,
        ApplicationEventPublisher events,
        UserTime userTime
    ) {
        this.goals = goals;
        this.tasks = tasks;
        this.subjects = subjects;
        this.planning = planning;
        this.events = events;
        this.userTime = userTime;
    }

    @Transactional(readOnly = true)
    public List<GoalView> goals() {
        return views(goals.findAllOwned(CurrentUser.id()));
    }

    @Transactional(readOnly = true)
    public List<GoalView> goals(UUID subjectId) {
        subjects.requireExists(subjectId);
        return views(goals.findOwnedBySubject(subjectId, CurrentUser.id()));
    }

    @Transactional(readOnly = true)
    public GoalView goal(UUID id) {
        return views(List.of(require(id))).getFirst();
    }

    public GoalView create(UUID subjectId, GoalInput input) {
        subjects.lockForTaskChange(subjectId);
        var goal = goals.save(new LearningGoal(subjectId, input.title(), input.description(), input.dueDate()));
        return views(List.of(goal)).getFirst();
    }

    public GoalView update(UUID id, GoalInput input) {
        var goal = require(id);
        subjects.lockForTaskChange(goal.getSubjectId());
        goal.update(input.title(), input.description(), input.dueDate());
        return views(List.of(goal)).getFirst();
    }

    public GoalView archive(UUID id) {
        var goal = require(id);
        subjects.lockForTaskChange(goal.getSubjectId());
        goal.archive();
        return views(List.of(goal)).getFirst();
    }

    public GoalView reopen(UUID id) {
        var goal = require(id);
        subjects.lockForTaskChange(goal.getSubjectId());
        goal.reopen();
        return views(List.of(goal)).getFirst();
    }

    public GoalView align(UUID id, AlignInput input) {
        var goal = require(id);
        subjects.lockForTaskChange(goal.getSubjectId());
        var conflicts = conflicting(goal, allTasks(List.of(goal)));
        if (goal.getDueDate() == null || conflicts.isEmpty()) throw new BusinessRuleException(
            "Суперечностей між датами немає"
        );
        if (input.mode() == AlignInput.Mode.TASKS_TO_GOAL) {
            conflicts
                .stream()
                .filter(t -> !t.isImported())
                .forEach(t -> t.changeDueDate(goal.getDueDate()));
        } else {
            goal.changeDueDate(conflicts.stream().map(Task::getDueDate).max(Comparator.naturalOrder()).orElseThrow());
        }
        return views(List.of(goal)).getFirst();
    }

    @Transactional(readOnly = true)
    public LearningGoal requireForTask(UUID goalId, UUID subjectId) {
        var goal = require(goalId);
        if (!goal.getSubjectId().equals(subjectId)) throw new BusinessRuleException(
            "Ціль має належати до тієї самої дисципліни, що й завдання"
        );
        if (goal.isArchived()) throw new BusinessRuleException("Ціль заархівована. Спершу відкрийте її повторно");
        return goal;
    }

    @EventListener
    @Order(2)
    public void deleteSubjectGoals(SubjectDeleting event) {
        goals.deleteBySubject(event.subjectId());
    }

    public void recheck(UUID goalId) {
        if (goalId == null) return;
        goals.findById(goalId).ifPresent(goal -> {
            if (goal.isArchived()) return;
            if (!progress(goalId).achieved()) return;
            Instant at = Instant.now();
            events.publishEvent(new GoalAchieved(goalId, goal.getTitle(), at, onTime(goal, at)));
        });
    }

    @Transactional(readOnly = true)
    public Map<UUID, LocalDate> dueDatesFor(Collection<Task> all) {
        var byId = all.stream().collect(Collectors.toMap(Task::getId, t -> t, (a, b) -> a));
        var goalIds = new HashSet<UUID>();
        for (var t : all) {
            var g = goalOf(t, byId);
            if (g != null) goalIds.add(g);
        }
        if (goalIds.isEmpty()) return Map.of();
        var due = new HashMap<UUID, LocalDate>();
        goals.findAllById(goalIds).forEach(g -> {
            if (g.getDueDate() != null) due.put(g.getId(), g.getDueDate());
        });
        var result = new HashMap<UUID, LocalDate>();
        for (var t : all) {
            var g = goalOf(t, byId);
            if (g != null && due.containsKey(g)) result.put(t.getId(), due.get(g));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public GoalProgress progress(UUID goalId) {
        return progressOf(tasks.findByGoalId(goalId));
    }

    private static GoalProgress progressOf(List<Task> main) {
        int done = (int) main
            .stream()
            .filter(t -> t.getStatus() == TaskStatus.DONE)
            .count();
        return GoalProgress.of(main.size(), done);
    }

    private static UUID goalOf(Task t, Map<UUID, Task> byId) {
        if (t.getGoalId() != null) return t.getGoalId();
        var parent = t.getParentTaskId() == null ? null : byId.get(t.getParentTaskId());
        return parent == null ? null : parent.getGoalId();
    }

    private boolean onTime(LearningGoal goal, Instant at) {
        if (goal.getDueDate() == null) return false;
        return !at.atZone(userTime.zone()).toLocalDate().isAfter(goal.getDueDate());
    }

    private LearningGoal require(UUID id) {
        return goals
            .findOwned(id, CurrentUser.id())
            .orElseThrow(() -> new ResourceNotFoundException("Ціль не знайдено"));
    }

    private Map<UUID, List<Task>> allTasks(Collection<LearningGoal> list) {
        if (list.isEmpty()) return Map.of();
        var ids = list.stream().map(LearningGoal::getId).toList();
        var main = tasks.findByGoalIdIn(ids);
        var children = main.isEmpty()
            ? List.<Task>of()
            : tasks.findByParentTaskIdIn(main.stream().map(Task::getId).toList());
        var parentGoal = main.stream().collect(Collectors.toMap(Task::getId, Task::getGoalId));
        var result = new HashMap<UUID, List<Task>>();
        for (var t : main) result.computeIfAbsent(t.getGoalId(), k -> new ArrayList<>()).add(t);
        for (var t : children)
            result.computeIfAbsent(parentGoal.get(t.getParentTaskId()), k -> new ArrayList<>()).add(t);
        return result;
    }

    private List<Task> conflicting(LearningGoal goal, Map<UUID, List<Task>> grouped) {
        if (goal.getDueDate() == null) return List.of();
        return grouped
            .getOrDefault(goal.getId(), List.of())
            .stream()
            .filter(t -> t.getDueDate() != null && t.getDueDate().isAfter(goal.getDueDate()))
            .filter(t -> t.getStatus() != TaskStatus.DONE)
            .toList();
    }

    private List<GoalView> views(List<LearningGoal> list) {
        var grouped = allTasks(list);
        var remaining = planning
            .issues()
            .stream()
            .collect(Collectors.toMap(Issue::taskId, Issue::remainingMinutes, Integer::sum));
        var result = new ArrayList<GoalView>();
        for (var goal : list) {
            var all = grouped.getOrDefault(goal.getId(), List.of());
            var main = all
                .stream()
                .filter(t -> t.getParentTaskId() == null)
                .toList();
            var progress = progressOf(main);
            int unallocated = all
                .stream()
                .mapToInt(t -> remaining.getOrDefault(t.getId(), 0))
                .sum();
            var conflicts = conflicting(goal, grouped)
                .stream()
                .map(t -> new GoalConflict(t.getId(), t.getTitle(), t.getDueDate(), goal.getDueDate(), t.isImported()))
                .toList();
            result.add(GoalView.of(goal, progress, unallocated, conflicts));
        }
        return result;
    }
}
