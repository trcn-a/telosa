package ua.studyplanner.recommendation.service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.common.time.UserTime;
import ua.studyplanner.planning.dto.Block;
import ua.studyplanner.planning.service.PlanningService;
import ua.studyplanner.planning.service.StudyHabitService;
import ua.studyplanner.prediction.dto.PredictionView;
import ua.studyplanner.prediction.service.DurationPredictionService;
import ua.studyplanner.recommendation.domain.*;
import ua.studyplanner.recommendation.dto.*;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.dto.TaskView;
import ua.studyplanner.task.service.TaskPlanningQueryService;

@Service
@Transactional(readOnly = true)
public class RecommendationService {

    private record Scored(TaskView task, int remaining, double habit) {}

    private final TaskPlanningQueryService tasks;
    private final PlanningService planning;
    private final StudyHabitService habits;
    private final DurationPredictionService predictions;
    private final RecommendationWeights weights;
    private final UserTime time;

    public RecommendationService(
        TaskPlanningQueryService tasks,
        PlanningService planning,
        StudyHabitService habits,
        DurationPredictionService predictions,
        RecommendationWeights weights,
        UserTime time
    ) {
        this.tasks = tasks;
        this.planning = planning;
        this.habits = habits;
        this.predictions = predictions;
        this.weights = weights;
        this.time = time;
    }

    public RecommendationReport now() {
        var zone = time.zone();
        var instant = time.now();
        var local = instant.atZone(zone).toLocalDateTime();
        var snapshot = tasks.snapshot();
        var state = planning.read();
        var settings = state.settings();
        int sessionMinutes =
            settings.sessionMinutes() > 0 ? settings.sessionMinutes() : RecommendationEngine.DEFAULT_SESSION_MINUTES;
        var predicted = predictions
            .predictions()
            .stream()
            .collect(Collectors.toMap(PredictionView::taskId, PredictionView::minutes, (a, b) -> a));

        var busy = new ArrayList<Block>(state.externalEvents());
        for (var b : state.sessions()) if (!"SKIPPED".equals(b.source())) busy.add(b);
        var nextBusy = busy
            .stream()
            .map(Block::start)
            .filter(s -> s.isAfter(local))
            .min(Comparator.naturalOrder());
        Optional<LocalDateTime> slotEnd = settings
            .availability()
            .stream()
            .filter(
                a ->
                    a.dayOfWeek() == local.getDayOfWeek().getValue() &&
                    !local.toLocalTime().isBefore(a.start()) &&
                    local.toLocalTime().isBefore(a.end())
            )
            .map(a -> local.toLocalDate().atTime(a.end()))
            .findFirst();
        boolean outside = slotEnd.isEmpty();
        var end = slotEnd.orElse(local.plusMinutes(sessionMinutes));
        if (nextBusy.isPresent() && nextBusy.get().isBefore(end)) end = nextBusy.get();
        int window = (int) Math.max(0, Duration.between(local, end).toMinutes());

        var titles = snapshot
            .tasks()
            .stream()
            .collect(Collectors.toMap(TaskView::id, t -> t, (a, b) -> a));
        RecommendationEngine.CurrentSession current = null;
        for (var b : state.sessions()) {
            boolean running = "RUNNING".equals(b.source());
            boolean planned =
                ("AUTO".equals(b.source()) || "PINNED".equals(b.source()) || "MANUAL".equals(b.source())) &&
                !b.start().isAfter(local) &&
                b.end().isAfter(local);
            var task = titles.get(b.taskId());
            if ((running || planned) && task != null && task.status() != TaskStatus.DONE) {
                current = new RecommendationEngine.CurrentSession(
                    b.taskId(),
                    running
                        ? "Таймер уже запущено"
                        : "Заплановане заняття зараз: " + b.start().toLocalTime() + "–" + b.end().toLocalTime()
                );
                break;
            }
        }

        var preferences = habits.analyze(snapshot, zone, instant);
        var parentsWithOpenChildren = snapshot
            .tasks()
            .stream()
            .filter(t -> t.parentTaskId() != null && t.status() != TaskStatus.DONE)
            .map(TaskView::parentTaskId)
            .collect(Collectors.toSet());
        var raw = new ArrayList<Scored>();
        for (var t : snapshot.tasks()) {
            if (
                t.status() == TaskStatus.DONE || !t.sourceAvailable() || parentsWithOpenChildren.contains(t.id())
            ) continue;
            Integer planned = t.planningMinutes(predicted.get(t.id()));
            int estimate = planned == null ? 30 : planned;
            int remaining = Math.max(15, estimate - t.actualMinutes());
            double habit = preferences.ready()
                ? preferences.score(t.id(), t.subjectId(), local, Math.min(remaining, sessionMinutes))
                : -1;
            raw.add(new Scored(t, remaining, habit));
        }
        double top = Math.max(0, raw.stream().mapToDouble(Scored::habit).max().orElse(0));
        var candidates = raw
            .stream()
            .map(c -> {
                Double relative = c.habit() < 0 ? null : top <= 1e-9 ? 0.5 : c.habit() / top;
                var t = c.task();
                return new RecommendationEngine.Candidate(
                    t.id(),
                    t.title(),
                    t.priority().ordinal(),
                    t.effectiveDue(),
                    c.remaining(),
                    relative
                );
            })
            .toList();

        var items = RecommendationEngine.recommend(
            local.toLocalDate(),
            window,
            outside,
            current,
            candidates,
            weights,
            sessionMinutes
        );
        double sum = weights.sum();
        var weightView = List.of(
            new Recommendation.Criterion("urgency", "Терміновість", 0, weights.urgency() / sum),
            new Recommendation.Criterion("priority", "Пріоритет", 0, weights.priority() / sum),
            new Recommendation.Criterion("remaining", "Залишок роботи", 0, weights.remaining() / sum),
            new Recommendation.Criterion("window", "Вікно часу", 0, weights.window() / sum),
            new Recommendation.Criterion("habit", "Звичні години", 0, weights.habit() / sum)
        );
        return new RecommendationReport(
            instant,
            window,
            outside,
            items,
            weightView,
            items.isEmpty() ? "Немає відкритих завдань для рекомендації" : null
        );
    }
}
