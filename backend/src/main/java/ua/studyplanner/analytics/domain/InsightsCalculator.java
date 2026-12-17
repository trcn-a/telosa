package ua.studyplanner.analytics.domain;

import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import ua.studyplanner.analytics.dto.Insight;
import ua.studyplanner.analytics.dto.Insight.Row;

public final class InsightsCalculator {

    private InsightsCalculator() {}

    public static final int MIN_OVERALL = 5,
        MIN_GROUP = 3,
        MIN_HABIT_SESSIONS = 5,
        MIN_HABIT_DAYS = 3,
        MIN_TREND = 6;

    public record EstimateFact(UUID subjectId, String subjectName, String type, int estimate, int actual) {}

    public record SessionFact(Instant start, int minutes, Integer plannedMinutes, boolean timer) {}

    public record ForecastFact(Instant at, double ape) {}

    public static List<Insight> compute(
        List<EstimateFact> estimates,
        List<SessionFact> sessions,
        List<ForecastFact> forecasts,
        ZoneId zone
    ) {
        return List.of(
            overall(estimates),
            group(
                "by_type",
                "Відхилення за типами завдань",
                estimates,
                EstimateFact::type,
                e -> label(e.type()),
                e -> plural(e.type())
            ),
            group(
                "by_subject",
                "Відхилення за предметами",
                estimates,
                e -> e.subjectId().toString(),
                EstimateFact::subjectName,
                e -> "завдання з предмета «" + e.subjectName() + "»"
            ),
            habitHours(sessions, zone),
            planTrend(sessions),
            forecastTrend(forecasts)
        );
    }

    static double median(List<Double> values) {
        var s = values.stream().sorted().toList();
        int m = s.size() / 2;
        return s.size() % 2 == 1 ? s.get(m) : (s.get(m - 1) + s.get(m)) / 2;
    }

    static int minutesOver(List<EstimateFact> facts) {
        return (int) Math.round(
            median(
                facts
                    .stream()
                    .map(f -> (double) (f.actual() - f.estimate()))
                    .toList()
            )
        );
    }

    static String duration(int minutes) {
        int m = Math.abs(minutes);
        if (m < 60) return m + " хв";
        return m % 60 == 0 ? m / 60 + " год" : m / 60 + " год " + (m % 60) + " хв";
    }

    static String signedMinutes(int m) {
        return (m > 0 ? "+" : m < 0 ? "−" : "") + duration(m);
    }

    static Insight overall(List<EstimateFact> e) {
        if (e.size() < MIN_OVERALL) return none(
            "deviation",
            "Відхилення від запланованого часу",
            e.size(),
            MIN_OVERALL
        );
        int m = minutesOver(e);
        String text =
            Math.abs(m) < 5
                ? "Ви добре відчуваєте, скільки часу піде на завдання."
                : m > 0
                  ? "У середньому ви витрачаєте на завдання на " + duration(m) + " більше, ніж плануєте."
                  : "У середньому ви витрачаєте на завдання на " + duration(m) + " менше, ніж плануєте.";
        return new Insight(
            "deviation",
            "Відхилення від запланованого часу",
            text,
            e.size(),
            MIN_OVERALL,
            true,
            List.of(new Row("Типова різниця з планом", signedMinutes(m), e.size()))
        );
    }

    static Insight group(
        String id,
        String title,
        List<EstimateFact> all,
        Function<EstimateFact, String> key,
        Function<EstimateFact, String> name,
        Function<EstimateFact, String> who
    ) {
        var groups = new LinkedHashMap<String, List<EstimateFact>>();
        for (var e : all) groups.computeIfAbsent(key.apply(e), k -> new ArrayList<>()).add(e);
        var ranked = new ArrayList<Map.Entry<List<EstimateFact>, Integer>>();
        int used = 0;
        for (var g : groups.values()) {
            if (g.size() < MIN_GROUP) continue;
            ranked.add(Map.entry(g, minutesOver(g)));
            used += g.size();
        }
        if (ranked.size() < 2) return none(id, title, all.size(), MIN_GROUP * 2);
        ranked.sort(
            Comparator.comparingInt((Map.Entry<List<EstimateFact>, Integer> r) -> Math.abs(r.getValue())).reversed()
        );
        var rows = ranked
            .stream()
            .map(r -> new Row(name.apply(r.getKey().getFirst()), signedMinutes(r.getValue()), r.getKey().size()))
            .toList();
        var top = ranked.getFirst();
        return new Insight(
            id,
            title,
            groupText(who.apply(top.getKey().getFirst()), top.getValue()),
            used,
            MIN_GROUP * 2,
            true,
            rows
        );
    }

    static String groupText(String who, int minutes) {
        if (Math.abs(minutes) < 5) return "Час на всі завдання ви плануєте приблизно точно.";
        return minutes > 0
            ? "На " + who + " ви витрачаєте в середньому на " + duration(minutes) + " більше, ніж плануєте."
            : "На " + who + " ви витрачаєте в середньому на " + duration(minutes) + " менше, ніж плануєте.";
    }

    static Insight habitHours(List<SessionFact> sessions, ZoneId zone) {
        var timer = sessions.stream().filter(SessionFact::timer).toList();
        var days = timer
            .stream()
            .map(s -> s.start().atZone(zone).toLocalDate())
            .collect(Collectors.toSet());
        if (timer.size() < MIN_HABIT_SESSIONS || days.size() < MIN_HABIT_DAYS) return none(
            "habit_hours",
            "Ваш продуктивний час",
            timer.size(),
            MIN_HABIT_SESSIONS
        );
        double[] byHour = new double[24];
        for (var s : timer) byHour[s.start().atZone(zone).getHour()] += s.minutes();
        int best = 0;
        double bestSum = -1;
        for (int h = 0; h < 24; h++) {
            double sum = byHour[h] + byHour[(h + 1) % 24];
            if (sum > bestSum) {
                bestSum = sum;
                best = h;
            }
        }
        return new Insight(
            "habit_hours",
            "Ваш продуктивний час",
            String.format(
                Locale.ROOT,
                "Найчастіше ви навчаєтеся з %02d:00 до %02d:00. Плануйте складні завдання на цей час.",
                best,
                (best + 2) % 24
            ),
            timer.size(),
            MIN_HABIT_SESSIONS,
            true,
            List.of(
                new Row(
                    "Найактивніші 2 години",
                    String.format(Locale.ROOT, "%02d:00–%02d:00", best, (best + 2) % 24),
                    timer.size()
                )
            )
        );
    }

    static Insight planTrend(List<SessionFact> sessions) {
        var planned = sessions
            .stream()
            .filter(s -> s.plannedMinutes() != null && s.plannedMinutes() > 0)
            .sorted(Comparator.comparing(SessionFact::start))
            .toList();
        if (planned.size() < MIN_TREND) return none("plan_trend", "Як ви тримаєтеся плану", planned.size(), MIN_TREND);
        int half = planned.size() / 2;
        int first = share(planned.subList(0, half)),
            last = share(planned.subList(half, planned.size()));
        String text =
            Math.abs(last - first) < 5
                ? "Ви стабільно виконуєте близько " + last + "% запланованого."
                : last > first
                  ? "Тепер ви виконуєте " + last + "% запланованого, раніше було " + first + "%. Так тримати!"
                  : "Останнім часом ви виконуєте " + last + "% запланованого, раніше було " + first + "%.";
        return new Insight(
            "plan_trend",
            "Як ви тримаєтеся плану",
            text,
            planned.size(),
            MIN_TREND,
            true,
            List.of(new Row("Раніше", first + "%", half), new Row("Нещодавно", last + "%", planned.size() - half))
        );
    }

    private static int share(List<SessionFact> list) {
        double p = 0,
            f = 0;
        for (var s : list) {
            p += s.plannedMinutes();
            f += Math.min(s.minutes(), s.plannedMinutes());
        }
        return p <= 0 ? 0 : (int) Math.round((f / p) * 100);
    }

    static Insight forecastTrend(List<ForecastFact> forecasts) {
        var sorted = forecasts.stream().sorted(Comparator.comparing(ForecastFact::at)).toList();
        if (sorted.size() < MIN_TREND) return none("forecast_trend", "Точність прогнозів", sorted.size(), MIN_TREND);
        int half = sorted.size() / 2;
        double first = mape(sorted.subList(0, half)),
            last = mape(sorted.subList(half, sorted.size()));
        String dir = Math.abs(last - first) < 3 ? "майже не змінилася" : last < first ? "зросла" : "знизилася";
        return new Insight(
            "forecast_trend",
            "Точність прогнозів",
            String.format(
                Locale.ROOT,
                "Точність прогнозів %s: середня похибка %.0f%% → %.0f%% (%d прикладів).",
                dir,
                first,
                last,
                sorted.size()
            ),
            sorted.size(),
            MIN_TREND,
            true,
            List.of(
                new Row("Раніше (MAPE)", String.format(Locale.ROOT, "%.0f%%", first), half),
                new Row("Нещодавно (MAPE)", String.format(Locale.ROOT, "%.0f%%", last), sorted.size() - half)
            )
        );
    }

    private static double mape(List<ForecastFact> list) {
        return list.stream().mapToDouble(ForecastFact::ape).average().orElse(0) * 100;
    }

    private static Insight none(String id, String title, int have, int need) {
        return new Insight(id, title, null, have, need, false, List.of());
    }

    private static String plural(String type) {
        return switch (type == null ? "" : type) {
            case "LABORATORY" -> "лабораторні роботи";
            case "PRACTICE" -> "практичні роботи";
            case "NOTES" -> "конспекти";
            case "EXAM_PREPARATION" -> "підготовку до екзаменів";
            default -> "інші завдання";
        };
    }

    private static String label(String type) {
        return switch (type == null ? "" : type) {
            case "LABORATORY" -> "Лабораторна";
            case "PRACTICE" -> "Практика";
            case "NOTES" -> "Конспект";
            case "EXAM_PREPARATION" -> "Підготовка до екзамену";
            case "OTHER" -> "Інше";
            default -> "Без типу";
        };
    }
}
