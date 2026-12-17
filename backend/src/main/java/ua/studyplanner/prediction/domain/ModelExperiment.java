package ua.studyplanner.prediction.domain;

import static ua.studyplanner.prediction.domain.DurationPredictor.*;
import static ua.studyplanner.prediction.domain.PredictionFeatures.*;

import java.time.*;
import java.util.*;
import ua.studyplanner.planning.domain.PlanningEngine;
import ua.studyplanner.planning.dto.Availability;
import ua.studyplanner.planning.dto.Issue;
import ua.studyplanner.planning.dto.Settings;
import ua.studyplanner.prediction.experiment.*;
import ua.studyplanner.task.dto.TaskSample;

public final class ModelExperiment {

    public static final int PLANNING_BATCH = 20;
    private static final int DAILY_MINUTES = 240;
    private final RegularizationSelector selector = new RegularizationSelector();

    public record PlanningOutcome(int unallocatedMinutes, int missedTasks, double computationMillis) {}

    public record ModelResult(
        String model,
        int examples,
        double mapePercent,
        double mae,
        double rmse,
        PlanningOutcome planning
    ) {}

    public record Report(
        String source,
        Long seed,
        String scenario,
        int examples,
        String note,
        List<ModelResult> rows
    ) {}

    private record Ridge(double lambda) implements Regressor {
        public String name() {
            return "RIDGE";
        }

        public Fitted fit(double[][] x, double[] y) {
            var m = RidgeRegression.fit(x, y, lambda);
            return m::predict;
        }
    }

    private record Linear() implements Regressor {
        public String name() {
            return "LINEAR";
        }

        public Fitted fit(double[][] x, double[] y) {
            return LinearRegression.fit(x, y);
        }
    }

    public Report run(List<TaskSample> history, String source, Long seed, String scenario) {
        var folds = PredictionEvaluator.folds(history)
            .stream()
            .filter(f -> {
                int withEstimate = (int) f
                    .training()
                    .stream()
                    .filter(s -> s.estimatedMinutes() != null)
                    .count();
                int sameType =
                    f.target().estimatedMinutes() != null ? withEstimate : f.training().size() - withEstimate;
                return f.training().size() >= MIN_SAMPLES_FOR_MODEL && sameType >= MIN_SAMPLES_FOR_MODEL / 2;
            })
            .toList();
        if (folds.size() < 3) return new Report(
            source,
            seed,
            scenario,
            folds.size(),
            "Недостатньо прикладів для порівняння: потрібно щонайменше 3 приклади після " +
                MIN_SAMPLES_FOR_MODEL +
                " завершених завдань (зараз " +
                folds.size() +
                ")",
            List.of()
        );

        var names = List.of("ESTIMATE", "MEDIAN", "LINEAR", "RIDGE", "TREE");
        var predictions = new LinkedHashMap<String, int[]>();
        for (var n : names) predictions.put(n, new int[folds.size()]);
        var actual = new int[folds.size()];
        var predictor = new DurationPredictor();
        for (int k = 0; k < folds.size(); k++) {
            var fold = folds.get(k);
            var training = fold.training();
            var target = fold.target();
            actual[k] = target.actualMinutes();
            var stats = Stats.of(training);
            int median = clamp(stats.median(target.subjectId()));
            predictions.get("MEDIAN")[k] = median;
            predictions.get("ESTIMATE")[k] = target.estimatedMinutes() != null ? target.estimatedMinutes() : median;
            double[][] x = new double[training.size()][];
            double[] y = new double[training.size()];
            for (int i = 0; i < training.size(); i++) {
                var s = training.get(i);
                double log = Math.log(s.actualMinutes());
                Double ratio = s.estimatedMinutes() == null ? null : log - Math.log(s.estimatedMinutes());
                x[i] = features(s, stats, log, ratio);
                y[i] = log - offset(s);
            }
            double[] row = features(target, stats, null, null);
            double lambda = selector.select(training).lambda();
            for (Regressor r : List.<Regressor>of(new Linear(), new Ridge(lambda), new DecisionTree()))
                predictions.get(r.name())[k] = minutes(r.fit(x, y).predict(row), target, stats);
        }

        var batch = Math.min(PLANNING_BATCH, folds.size());
        var batchTargets = folds
            .subList(folds.size() - batch, folds.size())
            .stream()
            .map(PredictionEvaluator.Fold::target)
            .toList();
        var rows = new ArrayList<ModelResult>();
        for (var e : predictions.entrySet()) {
            var p = e.getValue();
            double ape = 0,
                abs = 0,
                sq = 0;
            for (int k = 0; k < p.length; k++) {
                double err = p[k] - actual[k];
                ape += Math.abs(err) / actual[k];
                abs += Math.abs(err);
                sq += err * err;
            }
            int n = p.length;
            var batchPredictions = Arrays.copyOfRange(p, p.length - batch, p.length);
            var planning = simulate(batchTargets, batchPredictions);
            rows.add(
                new ModelResult(
                    e.getKey(),
                    n,
                    round((ape / n) * 100),
                    round(abs / n),
                    round(Math.sqrt(sq / n)),
                    planning
                )
            );
        }
        return new Report(
            source,
            seed,
            scenario,
            folds.size(),
            "Планування: симуляція на останніх " +
                batch +
                " прикладах; дедлайни виведені з фактичного часу (запас 20%), добовий ресурс " +
                DAILY_MINUTES +
                " хв.",
            rows
        );
    }

    private static int minutes(double predicted, TaskSample target, Stats stats) {
        double mu = predicted + offset(target);
        Integer estimate = target.estimatedMinutes();
        if (estimate != null) mu = Math.min(
            Math.log(estimate) + Math.log(4),
            Math.max(Math.log(estimate) - Math.log(4), mu)
        );
        else mu = Math.min(stats.maxLog + Math.log(2), Math.max(stats.minLog - Math.log(2), mu));
        return clamp(Math.exp(mu));
    }

    private PlanningOutcome simulate(List<TaskSample> targets, int[] predicted) {
        var availability = new ArrayList<Availability>();
        for (int d = 1; d <= 7; d++) availability.add(new Availability(d, LocalTime.of(9, 0), LocalTime.of(13, 0)));
        var settings = new Settings("UTC", false, 90, 60, availability, false, 0);
        var now = LocalDateTime.of(2026, 1, 5, 8, 0);
        var work = new ArrayList<PlanningEngine.Work>();
        double cumulative = 0;
        for (int i = 0; i < targets.size(); i++) {
            cumulative += targets.get(i).actualMinutes();
            long day = Math.max(0, (long) Math.ceil((cumulative * 1.2) / DAILY_MINUTES) - 1);
            work.add(
                new PlanningEngine.Work(
                    targets.get(i).id(),
                    targets.get(i).subjectId(),
                    "t" + i,
                    now.toLocalDate().plusDays(day),
                    targets.get(i).priority().ordinal(),
                    predicted[i]
                )
            );
        }
        long started = System.nanoTime();
        var result = new PlanningEngine().plan(now, settings, work, List.of());
        double millis = (System.nanoTime() - started) / 1_000_000.0;
        int unallocated = result.issues().stream().mapToInt(Issue::remainingMinutes).sum();
        var planned = new HashMap<UUID, Long>();
        for (var s : result.sessions())
            planned.merge(s.taskId(), Duration.between(s.start(), s.end()).toMinutes(), Long::sum);
        var unplaced = new HashSet<UUID>();
        for (var i : result.issues()) unplaced.add(i.taskId());
        int missed = 0;
        for (var t : targets)
            if (unplaced.contains(t.id()) || planned.getOrDefault(t.id(), 0L) < t.actualMinutes()) missed++;
        return new PlanningOutcome(unallocated, missed, Math.round(millis * 1000) / 1000.0);
    }

    public static String toCsv(Report report) {
        var sb = new StringBuilder(
            "source,seed,scenario,model,examples,mape_percent,mae_minutes,rmse_minutes,unallocated_minutes,missed_tasks,computation_ms\n"
        );
        for (var row : report.rows()) {
            var p = row.planning();
            sb.append(csv(report.source()))
                .append(',')
                .append(report.seed() == null ? "" : report.seed())
                .append(',')
                .append(csv(report.scenario()))
                .append(',')
                .append(row.model())
                .append(',')
                .append(row.examples())
                .append(',')
                .append(row.mapePercent())
                .append(',')
                .append(row.mae())
                .append(',')
                .append(row.rmse())
                .append(',')
                .append(p.unallocatedMinutes())
                .append(',')
                .append(p.missedTasks())
                .append(',')
                .append(p.computationMillis())
                .append('\n');
        }
        return sb.toString();
    }

    private static String csv(String v) {
        return v == null ? "" : v.contains(",") || v.contains("\"") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    private static int clamp(double v) {
        return (int) Math.max(1, Math.min(Math.round(v), 100_000));
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
