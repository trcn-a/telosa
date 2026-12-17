package ua.studyplanner.gamification.service;

import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.gamification.domain.*;
import ua.studyplanner.gamification.repository.AchievementRepository;

@Service
@Transactional
public class AchievementDataService {

    private final AchievementRepository achievements;

    public AchievementDataService(AchievementRepository achievements) {
        this.achievements = achievements;
    }

    public Set<String> earned() {
        return achievements.findCodes(CurrentUser.id());
    }

    public boolean record(String code, Instant at) {
        var id = new AchievementId(CurrentUser.id(), code);
        if (achievements.existsById(id)) return false;
        achievements.save(new UserAchievement(id, at));
        return true;
    }
}
