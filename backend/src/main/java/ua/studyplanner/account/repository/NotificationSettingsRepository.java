package ua.studyplanner.account.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import ua.studyplanner.account.domain.*;

public interface NotificationSettingsRepository extends JpaRepository<NotificationSettings, UUID> {}
