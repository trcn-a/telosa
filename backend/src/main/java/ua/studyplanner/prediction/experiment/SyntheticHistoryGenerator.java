package ua.studyplanner.prediction.experiment;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import ua.studyplanner.task.domain.*;
import ua.studyplanner.task.dto.TaskSample;

public final class SyntheticHistoryGenerator {

    public enum Scenario {
        STANDARD,
        SMALL_HISTORY,
        NONLINEAR,
        BEHAVIOR_SHIFT,
    }

    public record Params(
        int count,
        Set<TaskType> types,
        Map<Difficulty, Double> difficultyWeights,
        double estimateError,
        double noise,
        long seed,
        Scenario scenario,
        int subjects
    ) {
        public Params {
            if (count < 1 || count > 2000) throw new IllegalArgumentException(
                "Кількість завдань має бути від 1 до 2000"
            );
            if (types == null || types.isEmpty()) types = EnumSet.allOf(TaskType.class);
            if (difficultyWeights == null || difficultyWeights.isEmpty()) difficultyWeights = Map.of(
                Difficulty.LOW,
                1.0,
                Difficulty.MEDIUM,
                1.0,
                Difficulty.HIGH,
                1.0
            );
            if (estimateError < 0 || estimateError > 2) throw new IllegalArgumentException(
                "Похибка оцінки має бути від 0 до 2"
            );
            if (noise < 0 || noise > 2) throw new IllegalArgumentException("Шум має бути від 0 до 2");
            if (scenario == null) scenario = Scenario.STANDARD;
            if (subjects < 1 || subjects > 20) subjects = 3;
        }
    }

    private static final Map<TaskType, Double> TYPE_MINUTES = Map.of(
        TaskType.LABORATORY,
        120.0,
        TaskType.PRACTICE,
        75.0,
        TaskType.NOTES,
        40.0,
        TaskType.EXAM_PREPARATION,
        150.0,
        TaskType.OTHER,
        60.0
    );
    private static final Map<Difficulty, Double> DIFFICULTY_FACTOR = Map.of(
        Difficulty.LOW,
        0.7,
        Difficulty.MEDIUM,
        1.0,
        Difficulty.HIGH,
        1.6
    );
    private static final Instant ORIGIN = Instant.parse("2025-09-01T08:00:00Z");

    public List<TaskSample> generate(Params p) {
        var random = new Random(p.seed());
        int count = p.scenario() == Scenario.SMALL_HISTORY ? Math.min(p.count(), 12) : p.count();
        var subjectIds = new ArrayList<UUID>();
        var subjectFactor = new ArrayList<Double>();
        for (int i = 0; i < p.subjects(); i++) {
            subjectIds.add(uuid(random));
            subjectFactor.add(Math.exp(random.nextGaussian() * 0.2));
        }
        var types = new ArrayList<>(p.types());
        types.sort(Comparator.naturalOrder());
        var result = new ArrayList<TaskSample>();
        for (int i = 0; i < count; i++) {
            var type = types.get(random.nextInt(types.size()));
            var difficulty = pick(p.difficultyWeights(), random);
            var priority = Priority.values()[random.nextInt(3)];
            int subject = random.nextInt(p.subjects());
            boolean second = i >= count / 2;
            double signal = TYPE_MINUTES.get(type) * DIFFICULTY_FACTOR.get(difficulty) * subjectFactor.get(subject);
            if (p.scenario() == Scenario.NONLINEAR) {
                if (
                    difficulty == Difficulty.HIGH && (type == TaskType.LABORATORY || type == TaskType.EXAM_PREPARATION)
                ) signal *= 2.2;
                if (signal > 200) signal = 200 + (signal - 200) * 0.4;
            }
            double speed = p.scenario() == Scenario.BEHAVIOR_SHIFT && second ? 0.6 : 1.0;
            double actual = signal * speed * Math.exp(random.nextGaussian() * p.noise() * 0.5);
            double bias = p.scenario() == Scenario.BEHAVIOR_SHIFT && second ? 0.5 : -0.2;
            boolean hasEstimate = random.nextDouble() < 0.85;
            Integer estimate = hasEstimate
                ? clamp(signal * Math.exp(bias + random.nextGaussian() * p.estimateError()))
                : null;
            var created = ORIGIN.plus(i * 2L, ChronoUnit.DAYS);
            var available = created.plus(1, ChronoUnit.DAYS);
            result.add(
                new TaskSample(
                    uuid(random),
                    subjectIds.get(subject),
                    false,
                    0,
                    priority,
                    TaskStatus.DONE,
                    estimate,
                    clamp(actual),
                    created,
                    available,
                    type,
                    difficulty
                )
            );
        }
        return result;
    }

    private static int clamp(double minutes) {
        return (int) Math.max(5, Math.min(Math.round(minutes), 2000));
    }

    private static UUID uuid(Random r) {
        return new UUID(r.nextLong(), r.nextLong());
    }

    private static Difficulty pick(Map<Difficulty, Double> weights, Random random) {
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) throw new IllegalArgumentException("Вага складності має бути додатною");
        double r = random.nextDouble() * total;
        for (var d : Difficulty.values()) {
            r -= weights.getOrDefault(d, 0.0);
            if (r < 0) return d;
        }
        return Difficulty.HIGH;
    }
}
