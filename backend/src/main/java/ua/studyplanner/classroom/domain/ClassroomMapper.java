package ua.studyplanner.classroom.domain;

import java.time.*;
import java.util.Map;

public final class ClassroomMapper {
    private ClassroomMapper() {}
    public static final int MAX_TITLE = 200, MAX_DESCRIPTION = 5000, MAX_URL = 1000;

    @SuppressWarnings("unchecked")
    public static LocalDate dueDate(Map<String, Object> work, ZoneId zone) {
        var date = (Map<String, Object>) work.get("dueDate");
        if (date == null || date.get("year") == null || date.get("month") == null || date.get("day") == null) return null;
        var day = LocalDate.of(number(date.get("year")), number(date.get("month")), number(date.get("day")));
        var time = (Map<String, Object>) work.get("dueTime");
        if (time == null) return day;
        var at = LocalDateTime.of(day, LocalTime.of(number(time.get("hours")), number(time.get("minutes"))));
        return at.atZone(ZoneOffset.UTC).withZoneSameInstant(zone).toLocalDate();
    }

    public static String title(String value) {
        String text = value == null || value.isBlank() ? "Завдання Google Classroom" : value.strip();
        return cut(text, MAX_TITLE);
    }
    public static String description(String value) { return cut(value == null ? "" : value.strip(), MAX_DESCRIPTION); }
    public static String url(String value) { return value == null ? null : cut(value, MAX_URL); }

    private static String cut(String value, int max) { return value.length() <= max ? value : value.substring(0, max); }
    private static int number(Object value) { return value == null ? 0 : ((Number) value).intValue(); }
}
