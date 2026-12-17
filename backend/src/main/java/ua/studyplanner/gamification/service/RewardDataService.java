package ua.studyplanner.gamification.service;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.gamification.domain.CompletionReward;
import ua.studyplanner.gamification.domain.RewardPolicy;
import ua.studyplanner.gamification.repository.RewardRepository;

@Service
@Transactional
public class RewardDataService {

    public record Reward(int points, Instant completedAt, String kind) {}

    private final RewardRepository rewards;

    public RewardDataService(RewardRepository rewards) {
        this.rewards = rewards;
    }

    public boolean hasTask(UUID taskId, String kind) {
        return rewards.existsByTaskIdAndKind(taskId, kind);
    }

    public boolean hasGoal(UUID goalId, String kind) {
        return rewards.existsByGoalIdAndKind(goalId, kind);
    }

    public int subtaskPoints(UUID parentTaskId) {
        return parentTaskId == null ? 0 : (int) rewards.subtaskPoints(CurrentUser.id(), parentTaskId);
    }

    public int pointsOnDay(ZoneId zone, LocalDate day) {
        return (int) rewards.pointsBetween(
            CurrentUser.id(),
            day.atStartOfDay(zone).toInstant(),
            day.plusDays(1).atStartOfDay(zone).toInstant()
        );
    }

    public void recordTask(UUID taskId, UUID parentTaskId, String kind, int points, String basis, Instant at) {
        if (rewards.existsByTaskIdAndKind(taskId, kind)) return;
        var r = base(kind, points, basis, at);
        r.setTaskId(taskId);
        r.setParentTaskId(parentTaskId);
        rewards.save(r);
    }

    public void recordGoal(UUID goalId, String kind, int points, String basis, Instant at) {
        if (rewards.existsByGoalIdAndKind(goalId, kind)) return;
        var r = base(kind, points, basis, at);
        r.setGoalId(goalId);
        rewards.save(r);
    }

    private CompletionReward base(String kind, int points, String basis, Instant at) {
        var r = new CompletionReward();
        r.setId(UUID.randomUUID());
        r.setUserId(CurrentUser.id());
        r.setKind(kind);
        r.setPoints(points);
        r.setBasis(basis);
        r.setCompletedAt(at);
        return r;
    }

    public Map<UUID, LocalDate> completionDates(ZoneId zone) {
        var result = new HashMap<UUID, LocalDate>();
        for (var r : rewards.findByUserId(CurrentUser.id()))
            if (
                r.getCompletedAt() != null && r.getTaskId() != null && RewardPolicy.isCompletion(r.getKind())
            ) result.put(r.getTaskId(), r.getCompletedAt().atZone(zone).toLocalDate());
        return result;
    }

    public List<Reward> rewards() {
        return rewards
            .findByUserId(CurrentUser.id())
            .stream()
            .map(r -> new Reward(r.getPoints(), r.getCompletedAt(), r.getKind()))
            .toList();
    }
}
