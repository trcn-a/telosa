package ua.studyplanner.common.time;

import java.time.*;
import org.springframework.stereotype.Component;
import ua.studyplanner.common.exception.BusinessRuleException;

@Component
public class UserTime {

    private final UserZoneProvider zones;
    private final Clock clock;

    public UserTime(UserZoneProvider zones, Clock clock) {
        this.zones = zones;
        this.clock = clock;
    }

    public Instant now() {
        return clock.instant();
    }

    public ZoneId zone() {
        return zones.zone();
    }

    public OffsetDateTime store(LocalDateTime local) {
        if (local == null) return null;
        return resolve(local, zone());
    }

    public static OffsetDateTime resolve(LocalDateTime local, ZoneId zone) {
        var offsets = zone.getRules().getValidOffsets(local);
        if (offsets.isEmpty()) throw new BusinessRuleException(
            "Цей час не існує через перехід на літній час. Оберіть інший час."
        );
        return local.atOffset(offsets.getFirst());
    }

    public LocalDateTime display(OffsetDateTime instant) {
        return instant == null ? null : instant.atZoneSameInstant(zone()).toLocalDateTime();
    }
}
