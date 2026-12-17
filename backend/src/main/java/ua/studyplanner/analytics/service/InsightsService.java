package ua.studyplanner.analytics.service;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.analytics.domain.InsightsCalculator;
import ua.studyplanner.analytics.domain.InsightsCalculator.*;
import ua.studyplanner.analytics.dto.Insight;
import ua.studyplanner.common.time.UserTime;
import ua.studyplanner.prediction.domain.PredictionEvaluator;
import ua.studyplanner.session.domain.SessionSource;
import ua.studyplanner.session.domain.SessionStatus;
import ua.studyplanner.session.service.SessionPlanningService;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.service.TaskService;

@Service
@Transactional(readOnly = true)
public class InsightsService {

    private final TaskService tasks;
    private final SubjectService subjects;
    private final SessionPlanningService sessions;
    private final UserTime time;

    public InsightsService(TaskService tasks, SubjectService subjects, SessionPlanningService sessions, UserTime time) {
        this.tasks = tasks;
        this.subjects = subjects;
        this.sessions = sessions;
        this.time = time;
    }

    public List<Insight> insights() {
        var done = tasks
            .samples()
            .stream()
            .filter(s -> s.status() == TaskStatus.DONE && s.actualMinutes() > 0)
            .toList();
        var names = subjects
            .subjects()
            .stream()
            .collect(Collectors.toMap(s -> s.id(), s -> s.name(), (a, b) -> a));
        var estimates = done
            .stream()
            .filter(s -> s.estimatedMinutes() != null && s.estimatedMinutes() > 0)
            .map(s ->
                new EstimateFact(
                    s.subjectId(),
                    names.getOrDefault(s.subjectId(), "Без дисципліни"),
                    s.taskType() == null ? null : s.taskType().name(),
                    s.estimatedMinutes(),
                    s.actualMinutes()
                )
            )
            .toList();
        var sessionFacts = sessions
            .history()
            .stream()
            .filter(s -> s.status() == SessionStatus.COMPLETED && s.minutes() != null && s.minutes() > 0)
            .map(s ->
                new SessionFact(s.startedAt(), s.minutes(), s.plannedMinutes(), s.source() == SessionSource.TIMER)
            )
            .toList();
        var forecasts = new PredictionEvaluator()
            .evaluate(done)
            .observations()
            .stream()
            .map(o ->
                new ForecastFact(
                    o.target().createdAt(),
                    Math.abs(o.predicted() - o.target().actualMinutes()) / (double) o.target().actualMinutes()
                )
            )
            .toList();
        return InsightsCalculator.compute(estimates, sessionFacts, forecasts, time.zone());
    }
}
