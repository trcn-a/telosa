package ua.studyplanner.planning.domain;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import ua.studyplanner.planning.dto.*;

public final class PlanningEngine {

    public record Work(UUID id, UUID subjectId, String title, LocalDate due, int priority, int minutes) {
        public Work(UUID id, String title, LocalDate due, int priority, int minutes) {
            this(id, null, title, due, priority, minutes);
        }
    }

    public record Result(List<Block> sessions, List<Issue> issues) {}

    private record Candidate(LocalDateTime start, int minutes, double score) {}

    private record DayPlan(List<Block> sessions, int remaining) {}

    private static final Comparator<Work> BY_DEADLINE = Comparator.comparing((Work w) ->
        w.due() == null ? LocalDate.MAX : w.due()
    )
        .thenComparing(Comparator.comparingInt(Work::priority).reversed())
        .thenComparing(w -> w.id().toString());

    public Result plan(LocalDateTime now, Settings settings, List<Work> work, List<Block> occupied) {
        return plan(now, settings, work, occupied, ActivityPreferences.empty());
    }

    public Result plan(
        LocalDateTime now,
        Settings settings,
        List<Work> work,
        List<Block> occupied,
        ActivityPreferences habits
    ) {
        var free = freeIntervals(now, settings, occupied);
        var usedHabits = settings.habitAware() ? habits : ActivityPreferences.empty();
        var ordered = new ArrayList<>(work);
        ordered.sort(BY_DEADLINE);
        var focused = schedule(now, settings, ordered, free, usedHabits, true);
        if (focused.issues().isEmpty()) return focused;

        var early = schedule(now, settings, ordered, free, ActivityPreferences.empty(), false);
        return missingMinutes(early) < missingMinutes(focused) ? early : focused;
    }

    private int missingMinutes(Result result) {
        return result.issues().stream().mapToInt(Issue::remainingMinutes).sum();
    }

    private Result schedule(
        LocalDateTime now,
        Settings settings,
        List<Work> ordered,
        List<Block> free,
        ActivityPreferences habits,
        boolean preferFreeDays
    ) {
        var sessions = new ArrayList<Block>();
        var issues = new ArrayList<Issue>();
        var studyDays = new HashSet<LocalDate>();
        for (var task : ordered) {
            int remaining = (int) Math.ceil(task.minutes() / 15.0) * 15;
            if (remaining <= 0) continue;
            if (task.due() != null && task.due().isBefore(now.toLocalDate())) {
                issues.add(new Issue(task.id(), task.title(), "Дедлайн минув. Оновіть дату виконання", remaining));
                continue;
            }
            var days = new LinkedHashMap<LocalDate, List<Block>>();
            for (var slot : free) {
                var date = slot.start().toLocalDate();
                if (task.due() != null && date.isAfter(task.due())) break;
                days.computeIfAbsent(date, ignored -> new ArrayList<>()).add(slot);
            }
            var plan = place(task, remaining, settings, days, habits, studyDays, preferFreeDays);
            for (var block : plan.sessions()) {
                free = reserve(free, block, settings.breakMinutes());
                studyDays.add(block.start().toLocalDate());
            }
            sessions.addAll(plan.sessions());
            if (plan.remaining() > 0) issues.add(
                new Issue(
                    task.id(),
                    task.title(),
                    "Недостатньо доступного часу до дедлайну або в межах плану",
                    plan.remaining()
                )
            );
        }
        sessions.sort(Comparator.comparing(Block::start));
        return new Result(sessions, issues);
    }

    public List<TaskCushion> cushions(LocalDateTime now, Settings settings, List<Work> work, List<Block> occupied) {
        var dated = work
            .stream()
            .filter(w -> w.due() != null && !w.due().isBefore(now.toLocalDate()))
            .sorted(BY_DEADLINE)
            .toList();
        if (dated.isEmpty()) return List.of();
        int days = (int) Math.min(
            366,
            Math.max(settings.horizonDays(), ChronoUnit.DAYS.between(now.toLocalDate(), dated.getLast().due()) + 1)
        );
        var wide = new Settings(
            settings.zoneId(),
            settings.autoReplan(),
            days,
            settings.sessionMinutes(),
            settings.availability(),
            settings.habitAware(),
            settings.breakMinutes()
        );
        var free = freeIntervals(now, wide, occupied);
        var result = new ArrayList<TaskCushion>();
        long cumulative = 0;
        for (var w : dated) {
            cumulative += w.minutes();
            long available = 0;
            for (var slot : free) {
                if (slot.start().toLocalDate().isAfter(w.due())) break;
                available += Math.max(0, Duration.between(slot.start(), slot.end()).toMinutes());
            }
            long cushion = available - cumulative;
            String level = cushion < 0 ? "LATE" : cushion < Math.max(60, cumulative / 5) ? "TIGHT" : "OK";
            result.add(new TaskCushion(w.id(), w.title(), w.due(), w.minutes(), (int) available, (int) cushion, level));
        }
        return result;
    }

    static final int MIN_SESSION_MINUTES = 25;

    static List<Integer> sessionSizes(int remaining, int limit) {
        var sizes = new ArrayList<Integer>();
        int full = remaining / limit,
            rest = remaining % limit;
        if (full == 0 || rest == 0 || rest >= Math.min(MIN_SESSION_MINUTES, limit)) {
            for (int i = 0; i < full; i++) sizes.add(limit);
            if (rest > 0) sizes.add(rest);
            return sizes;
        }
        for (int i = 0; i < full - 1; i++) sizes.add(limit);
        int tail = limit + rest;
        if (rest <= limit / 4) {
            sizes.add(tail);
            return sizes;
        }
        int first = ((tail / 2 + 4) / 5) * 5;
        sizes.add(first);
        sizes.add(tail - first);
        return sizes;
    }

    private DayPlan place(
        Work task,
        int remaining,
        Settings settings,
        Map<LocalDate, List<Block>> days,
        ActivityPreferences habits,
        Set<LocalDate> studyDays,
        boolean preferFreeDays
    ) {
        if (preferFreeDays) {
            DayPlan bestDay = null;
            boolean bestDayEmpty = false;
            int minimumSessions = sessionSizes(remaining, settings.sessionMinutes()).size();
            for (var day : days.entrySet()) {
                var plan = fillDay(task, remaining, settings, day.getValue(), habits);
                if (plan.remaining() != 0) continue;
                boolean emptyDay = !studyDays.contains(day.getKey());
                int count = plan.sessions().size();
                if (emptyDay && count == minimumSessions) return plan;
                if (
                    bestDay == null ||
                    count < bestDay.sessions().size() ||
                    (count == bestDay.sessions().size() && emptyDay && !bestDayEmpty)
                ) {
                    bestDay = plan;
                    bestDayEmpty = emptyDay;
                }
            }
            if (bestDay != null) return bestDay;
        }
        var sessions = new ArrayList<Block>();
        for (var slots : days.values()) {
            var dayFree = sessions.isEmpty() ? slots : reserve(slots, sessions.getLast(), settings.breakMinutes());
            var plan = fillDay(task, remaining, settings, dayFree, habits);
            sessions.addAll(plan.sessions());
            remaining = plan.remaining();
            if (remaining == 0) break;
        }
        return new DayPlan(sessions, remaining);
    }

    private DayPlan fillDay(Work task, int remaining, Settings settings, List<Block> free, ActivityPreferences habits) {
        var sessions = new ArrayList<Block>();
        while (remaining > 0) {
            int wanted = sessionSizes(remaining, settings.sessionMinutes()).getFirst();
            Candidate best = choose(free, task, wanted, habits);
            if (best == null) break;
            var block = new Block(
                UUID.randomUUID(),
                task.id(),
                task.title(),
                best.start(),
                best.start().plusMinutes(best.minutes()),
                "AUTO"
            );
            sessions.add(block);
            free = reserve(free, block, settings.breakMinutes());
            remaining -= best.minutes();
        }
        sessions.sort(Comparator.comparing(Block::start));
        return new DayPlan(sessions, remaining);
    }

    private List<Block> reserve(List<Block> free, Block block, int breakMinutes) {
        return subtract(free, block.start().minusMinutes(breakMinutes), block.end().plusMinutes(breakMinutes));
    }

    private Candidate choose(List<Block> free, Work task, int wanted, ActivityPreferences habits) {
        Candidate best = null;
        int shortest = Math.min(wanted, MIN_SESSION_MINUTES);
        for (var slot : free) {
            var first = ceilQuarter(slot.start());
            int available = (int) Duration.between(first, slot.end()).toMinutes();
            int use = Math.min(wanted, available);
            if (use < shortest || (best != null && use < best.minutes())) continue;
            if (!habits.ready()) {
                if (use == wanted) return new Candidate(first, use, 0);
                if (best == null || use > best.minutes()) best = new Candidate(first, use, 0);
                continue;
            }
            for (var start = first; !start.plusMinutes(use).isAfter(slot.end()); start = start.plusMinutes(15)) {
                double score = habits.score(task.id(), task.subjectId(), start, use);
                if (best == null || use > best.minutes() || score > best.score() + 1e-9) best = new Candidate(
                    start,
                    use,
                    score
                );
            }
        }
        return best;
    }

    static LocalDateTime ceilQuarter(LocalDateTime time) {
        var t = time.withSecond(0).withNano(0);
        if (t.isBefore(time)) t = t.plusMinutes(1);
        int extra = (15 - (t.getMinute() % 15)) % 15;
        return t.plusMinutes(extra);
    }

    private ArrayList<Block> freeIntervals(LocalDateTime now, Settings settings, List<Block> occupied) {
        var free = new ArrayList<Block>();
        for (int d = 0; d < settings.horizonDays(); d++) {
            LocalDate date = now.toLocalDate().plusDays(d);
            for (var a : settings.availability())
                if (a.dayOfWeek() == date.getDayOfWeek().getValue()) {
                    LocalDateTime start = date.atTime(a.start()),
                        end = date.atTime(a.end());
                    if (start.isBefore(now)) start = now;
                    if (start.isBefore(end)) addStableIntervals(free, start, end, ZoneId.of(settings.zoneId()));
                }
        }
        free.sort(Comparator.comparing(Block::start));
        for (var busy : occupied) {
            int gap = busy.taskId() == null ? 0 : settings.breakMinutes();
            free = subtract(free, busy.start().minusMinutes(gap), busy.end().plusMinutes(gap));
        }
        return free;
    }

    private ArrayList<Block> subtract(List<Block> free, LocalDateTime start, LocalDateTime end) {
        var next = new ArrayList<Block>();
        for (var slot : free) {
            if (!start.isBefore(slot.end()) || !end.isAfter(slot.start())) {
                next.add(slot);
                continue;
            }
            if (slot.start().isBefore(start)) next.add(new Block(null, null, "", slot.start(), start, "FREE"));
            if (end.isBefore(slot.end())) next.add(new Block(null, null, "", end, slot.end(), "FREE"));
        }
        return next;
    }

    private void addStableIntervals(List<Block> result, LocalDateTime start, LocalDateTime end, ZoneId zone) {
        LocalDateTime opened = null;
        for (var cursor = start; cursor.isBefore(end); ) {
            var next = cursor.plusMinutes(1);
            if (next.isAfter(end)) next = end;
            var a = zone.getRules().getValidOffsets(cursor);
            var b = zone.getRules().getValidOffsets(next);
            boolean valid = a.size() == 1 && b.size() == 1 && a.getFirst().equals(b.getFirst());
            if (valid && opened == null) opened = cursor;
            if (!valid && opened != null) {
                result.add(new Block(null, null, "", opened, cursor, "FREE"));
                opened = null;
            }
            cursor = next;
        }
        if (opened != null) result.add(new Block(null, null, "", opened, end, "FREE"));
    }
}
