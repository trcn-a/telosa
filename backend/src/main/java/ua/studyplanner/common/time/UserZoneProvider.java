package ua.studyplanner.common.time;

import java.time.ZoneId;

public interface UserZoneProvider {
    ZoneId zone();
}
