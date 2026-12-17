package ua.studyplanner.planning.service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.googlecalendar.service.GoogleCalendarQueryService;
import ua.studyplanner.notification.dto.NoticeRequested;
import ua.studyplanner.planning.domain.*;
import ua.studyplanner.planning.dto.*;
import ua.studyplanner.prediction.dto.PredictionView;
import ua.studyplanner.prediction.service.DurationPredictionService;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.dto.PlanningSnapshot;
import ua.studyplanner.task.dto.TaskView;
import ua.studyplanner.task.service.TaskPlanningQueryService;

@Service
@Transactional
public class PlanningService {

    private final PlanningDataService repository;
    private final CalendarEventDataService calendars;
    private final TaskPlanningQueryService tasks;
    private final DurationPredictionService predictions;
    private final StudyHabitService habits;
    private final GoogleCalendarQueryService google;
    private final ApplicationEventPublisher events;
    private final PlanningSessions sessions;
    private final AccountAccess accounts;
    private final Clock clock;

    public PlanningService(
        PlanningDataService repository,
        CalendarEventDataService calendars,
        TaskPlanningQueryService tasks,
        DurationPredictionService predictions,
        StudyHabitService habits,
        GoogleCalendarQueryService google,
        ApplicationEventPublisher events,
        PlanningSessions sessions,
        AccountAccess accounts,
        Clock clock
    ) {
        this.repository = repository;
        this.calendars = calendars;
        this.tasks = tasks;
        this.predictions = predictions;
        this.habits = habits;
        this.google = google;
        this.events = events;
        this.sessions = sessions;
        this.accounts = accounts;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Settings settings() {
        return repository.settings();
    }

    public State saveSettings(Settings input) {
        PlanningSettingsValidator.validate(input);
        lockForChange();
        repository.saveSettings(input);
        refresh(false);
        return read();
    }

    public void lockForChange() {
        accounts.lockCurrent();
        repository.lock();
    }

    public State generate() {
        lockForChange();
        refresh(true);
        return read();
    }

    public void refreshAutomatically() {
        lockForChange();
        refresh(false);
    }

    @Transactional(readOnly = true)
    public State read() {
        var settings = repository.settings();
        var snapshot = tasks.snapshot();
        var titles = snapshot.tasks().stream().collect(Collectors.toMap(TaskView::id, TaskView::title));
        var displayed = new ArrayList<>(sessions.planned());
        displayed.addAll(sessions.recorded());
        var blocks = displayed
            .stream()
            .map(b ->
                new Block(b.id(), b.taskId(), titles.getOrDefault(b.taskId(), ""), b.start(), b.end(), b.source())
            )
            .toList();
        var preferences = habits.analyze(snapshot, settings.zone(), clock.instant());
        return new State(
            settings,
            blocks,
            externalEvents(settings),
            repository.issues(),
            habits.summary(preferences),
            cushions(settings, snapshot)
        );
    }

    private List<TaskCushion> cushions(Settings settings, PlanningSnapshot snapshot) {
        Instant instant = clock.instant();
        LocalDateTime now = LocalDateTime.ofInstant(instant, settings.zone()).withSecond(0).withNano(0);
        var all = snapshot.tasks();
        var parents = parentIds(all);
        var estimates = estimates();
        var work = new ArrayList<PlanningEngine.Work>();
        for (var task : all) {
            if (!pending(task) || parents.contains(task.id()) || task.effectiveDue() == null) continue;
            Integer total = task.planningMinutes(estimates.get(task.id()));
            if (total == null) continue;
            int remaining = total - spentMinutes(task, instant);
            if (remaining > 0) work.add(work(task, remaining));
        }
        var planned = work.stream().map(PlanningEngine.Work::id).collect(Collectors.toSet());
        var occupied = new ArrayList<>(externalEvents(settings));
        for (var block : manualBlocks(all))
            if (!planned.contains(block.taskId())) occupied.add(
                new Block(block.id(), null, block.title(), block.start(), block.end(), "MANUAL")
            );
        return new PlanningEngine().cushions(now, settings, work, occupied);
    }

    public State removeEvent(UUID id) {
        lockForChange();
        calendars.remove(id);
        refresh(false);
        return read();
    }

    public State removeImportedEvents(String title) {
        lockForChange();
        calendars.removeImported(title);
        refresh(false);
        return read();
    }

    public State moveSession(UUID id, LocalDateTime start, boolean manualTask) {
        lockForChange();
        var original = sessions.requirePlanned(id, manualTask);
        var settings = settings();
        var zone = settings.zone();
        var oldStart = original.startedAt().atZone(zone).toLocalDateTime();
        var end = start.plus(Duration.between(oldStart, original.endedAt().atZone(zone).toLocalDateTime()));
        if (
            start.isBefore(LocalDateTime.ofInstant(clock.instant(), zone)) ||
            !start.toLocalDate().equals(end.minusNanos(1).toLocalDate())
        ) throw new BusinessRuleException("Оберіть майбутній час у межах одного дня");
        var all = tasks.snapshot().tasks();
        var task = all
            .stream()
            .filter(t -> t.id().equals(original.taskId()))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Завдання не знайдено"));
        if (!pending(task)) throw new BusinessRuleException("Завершене завдання не можна перепланувати");
        if (task.effectiveDue() != null && end.isAfter(task.effectiveDue().plusDays(1).atStartOfDay())) {
            throw new BusinessRuleException("Заняття має завершитися до дедлайну");
        }
        var occupied = new ArrayList<>(sessions.planned());
        occupied.addAll(sessions.recorded());
        occupied.addAll(externalEvents(settings));
        occupied.addAll(manualBlocks(all));
        if (
            occupied
                .stream()
                .filter(b -> !b.id().equals(original.id()) && !(manualTask && b.id().equals(original.taskId())))
                .anyMatch(b -> start.isBefore(b.end()) && end.isAfter(b.start()))
        ) throw new BusinessRuleException("Цей час уже зайнятий іншим заняттям або подією");
        sessions.move(original.id(), start, end);
        return read();
    }

    private void refresh(boolean force) {
        var settings = repository.settings();
        if (!force && !settings.autoReplan()) return;
        var snapshot = tasks.snapshot();
        var all = snapshot.tasks();
        var byId = all.stream().collect(Collectors.toMap(TaskView::id, t -> t));
        Instant instant = clock.instant();
        LocalDateTime now = LocalDateTime.ofInstant(instant, settings.zone()).withSecond(0).withNano(0).plusMinutes(1);
        var external = externalEvents(settings);
        String signature = PlanningSignature.of(settings, snapshot, external, now.toLocalDate());
        var previous = sessions.planned();
        boolean missed = previous.stream().anyMatch(b -> !b.end().isAfter(now) && pending(byId.get(b.taskId())));
        if (!force && signature.equals(repository.fingerprint()) && !missed) return;

        var occupied = new ArrayList<>(external);
        occupied.addAll(sessions.recorded());
        var fixed = new ArrayList<Block>();
        for (var block : manualBlocks(all)) {
            occupied.add(block);
            if (block.end().isAfter(now) && pending(byId.get(block.taskId()))) fixed.add(block);
        }
        for (var block : previous) {
            if (
                pending(byId.get(block.taskId())) &&
                block.end().isAfter(now) &&
                (block.source().equals("PINNED") || !block.start().isAfter(now))
            ) {
                fixed.add(block);
                occupied.add(block);
            }
        }

        var estimates = estimates();
        var parents = parentIds(all);
        var work = new ArrayList<PlanningEngine.Work>();
        var issues = new ArrayList<Issue>();
        for (var task : all) {
            if (!pending(task) || parents.contains(task.id()) || task.timerStartedAt() != null) continue;
            Integer total = task.planningMinutes(estimates.get(task.id()));
            if (total == null) {
                issues.add(
                    new Issue(task.id(), task.title(), "Задайте тривалість: для прогнозу ще недостатньо даних", 0)
                );
                continue;
            }
            int remaining = total - task.actualMinutes();
            if (remaining <= 0) {
                issues.add(
                    new Issue(
                        task.id(),
                        task.title(),
                        "Оцінений час вичерпано. Уточніть тривалість або завершіть завдання",
                        0
                    )
                );
                continue;
            }
            for (var b : fixed)
                if (task.id().equals(b.taskId())) {
                    remaining -= (int) Duration.between(b.start().isBefore(now) ? now : b.start(), b.end()).toMinutes();
                }
            if (remaining > 0) work.add(work(task, remaining));
        }
        var preferences = habits.analyze(snapshot, settings.zone(), instant);
        var result = new PlanningEngine().plan(now, settings, work, occupied, preferences);
        issues.addAll(result.issues());
        var retained = fixed.stream().map(Block::id).collect(Collectors.toSet());
        for (var block : previous) {
            boolean active = pending(byId.get(block.taskId()));
            if ((active && !retained.contains(block.id())) || (!active && block.start().isAfter(now))) {
                sessions.remove(block.id());
            }
        }
        sessions.add(result.sessions());
        repository.replaceIssues(issues);
        repository.saveFingerprint(signature);
        var after = sessions.planned();
        if (!previous.isEmpty() && !scheduleKeys(previous).equals(scheduleKeys(after))) events.publishEvent(
            new NoticeRequested(
                "plan:" + UUID.randomUUID(),
                "PLAN",
                "Навчальний план оновлено",
                "Перевір розташування занять у календарі."
            )
        );
    }

    private List<Block> externalEvents(Settings settings) {
        var blocks = new ArrayList<>(calendars.events());
        var zone = settings.zone();
        for (var event : google.events())
            blocks.add(
                new Block(
                    event.id(),
                    null,
                    event.title(),
                    event.start().atZone(zone).toLocalDateTime(),
                    event.end().atZone(zone).toLocalDateTime(),
                    "GOOGLE"
                )
            );
        return blocks;
    }

    private static List<Block> manualBlocks(List<TaskView> all) {
        return all
            .stream()
            .filter(t -> t.scheduledStart() != null && t.scheduledEnd() != null)
            .map(t -> new Block(t.id(), t.id(), t.title(), t.scheduledStart(), t.scheduledEnd(), "MANUAL"))
            .toList();
    }

    private Map<UUID, Integer> estimates() {
        return predictions
            .predictions()
            .stream()
            .collect(Collectors.toMap(PredictionView::taskId, PredictionView::minutes));
    }

    private static Set<UUID> parentIds(List<TaskView> all) {
        return all.stream().map(TaskView::parentTaskId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    private static int spentMinutes(TaskView task, Instant now) {
        int spent = task.actualMinutes();
        if (task.timerStartedAt() != null) spent += (int) Math.max(
            0,
            Duration.between(task.timerStartedAt(), now).toMinutes()
        );
        return spent;
    }

    private static PlanningEngine.Work work(TaskView task, int remaining) {
        return new PlanningEngine.Work(
            task.id(),
            task.subjectId(),
            task.title(),
            task.effectiveDue(),
            task.priority().ordinal(),
            remaining
        );
    }

    private Set<String> scheduleKeys(List<Block> blocks) {
        return blocks
            .stream()
            .map(b -> b.taskId() + ":" + b.start() + ":" + b.end())
            .collect(Collectors.toSet());
    }

    private boolean pending(TaskView task) {
        return task != null && task.status() != TaskStatus.DONE;
    }
}
