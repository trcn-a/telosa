package ua.studyplanner.common.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AppTime {
    private final Instant demoTime;

    public AppTime(@Value("${app.demo-date:}") String demoDate) {
        demoTime = demoDate.isBlank() ? null
            : LocalDate.parse(demoDate).atTime(LocalTime.NOON).atZone(ZoneId.of("Europe/Kyiv")).toInstant();
    }

    public Instant now() {
        return demoTime == null ? Instant.now() : demoTime;
    }

    public Instant demoTime() {
        return demoTime;
    }
}
