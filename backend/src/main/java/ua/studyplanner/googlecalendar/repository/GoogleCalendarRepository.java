package ua.studyplanner.googlecalendar.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ua.studyplanner.googlecalendar.domain.*;

public interface GoogleCalendarRepository extends JpaRepository<CalendarConnection, UUID> {
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CalendarConnection e set e.userId=:owner where e.userId=:legacy")
    int reassignOwner(@Param("owner") UUID owner, @Param("legacy") UUID legacy);
}
