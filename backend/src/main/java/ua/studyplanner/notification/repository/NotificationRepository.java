package ua.studyplanner.notification.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import ua.studyplanner.notification.domain.*;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    boolean existsByUserIdAndEventKey(UUID userId, String eventKey);
    List<Notification> findTop100ByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);
    List<Notification> findByUserIdAndReadAtIsNull(UUID userId);
    List<Notification> findByUserIdAndKindInAndReadAtIsNull(UUID userId, Collection<String> kinds);
}
