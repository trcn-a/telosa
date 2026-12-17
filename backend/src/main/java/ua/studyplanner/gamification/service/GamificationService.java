package ua.studyplanner.gamification.service;

import java.time.*;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.account.service.AccountDataService;
import ua.studyplanner.common.time.UserTime;
import ua.studyplanner.gamification.domain.GamificationRules;
import ua.studyplanner.gamification.domain.RewardPolicy;
import ua.studyplanner.gamification.domain.RewardRules;
import ua.studyplanner.gamification.dto.GamificationView;
import ua.studyplanner.goal.dto.GoalAchieved;
import ua.studyplanner.notification.dto.NoticeRequested;
import ua.studyplanner.task.dto.TaskCompleted;

@Service
public class GamificationService {

    private final AccountDataService profiles;
    private final RewardDataService rewards;
    private final AchievementDataService achievements;
    private final AccountAccess accounts;
    private final ApplicationEventPublisher events;
    private final RewardRules rules;
    private final UserTime time;

    public GamificationService(
        AchievementDataService achievements,
        AccountDataService profiles,
        RewardDataService rewards,
        ApplicationEventPublisher events,
        AccountAccess accounts,
        RewardRules rules,
        UserTime time
    ) {
        this.achievements = achievements;
        this.profiles = profiles;
        this.accounts = accounts;
        this.rewards = rewards;
        this.events = events;
        this.rules = rules;
        this.time = time;
    }

    @EventListener
    @Transactional
    public void completed(TaskCompleted event) {
        accounts.lockCurrent();
        var zone = time.zone();
        var day = event.completedAt().atZone(zone).toLocalDate();
        String kind = event.subtask() ? RewardPolicy.SUBTASK_COMPLETION : RewardPolicy.TASK_COMPLETION;
        if (!rewards.hasTask(event.taskId(), kind)) {
            var decision = RewardPolicy.completion(
                rules,
                event.subtask(),
                event.subtask() ? rewards.subtaskPoints(event.parentTaskId()) : 0,
                rewards.pointsOnDay(zone, day)
            );
            rewards.recordTask(
                event.taskId(),
                event.parentTaskId(),
                kind,
                decision.points(),
                decision.basis(),
                event.completedAt()
            );
        }
        if (
            !event.subtask() &&
            RewardPolicy.onTime(day, event.effectiveDue()) &&
            !rewards.hasTask(event.taskId(), RewardPolicy.ON_TIME_BONUS)
        ) {
            var decision = RewardPolicy.onTimeBonus(rules, rewards.pointsOnDay(zone, day));
            rewards.recordTask(
                event.taskId(),
                null,
                RewardPolicy.ON_TIME_BONUS,
                decision.points(),
                decision.basis(),
                event.completedAt()
            );
        }
        captureAchievements(event.completedAt());
    }

    @EventListener
    @Transactional
    public void goalAchieved(GoalAchieved event) {
        accounts.lockCurrent();
        var zone = time.zone();
        var day = event.achievedAt().atZone(zone).toLocalDate();
        if (!rewards.hasGoal(event.goalId(), RewardPolicy.GOAL_ACHIEVEMENT)) {
            var decision = RewardPolicy.goalAchievement(rules, rewards.pointsOnDay(zone, day));
            rewards.recordGoal(
                event.goalId(),
                RewardPolicy.GOAL_ACHIEVEMENT,
                decision.points(),
                decision.basis(),
                event.achievedAt()
            );
        }
        if (event.onTime() && !rewards.hasGoal(event.goalId(), RewardPolicy.GOAL_ON_TIME_BONUS)) {
            var decision = RewardPolicy.goalOnTimeBonus(rules, rewards.pointsOnDay(zone, day));
            rewards.recordGoal(
                event.goalId(),
                RewardPolicy.GOAL_ON_TIME_BONUS,
                decision.points(),
                decision.basis(),
                event.achievedAt()
            );
        }
        captureAchievements(event.achievedAt());
    }

    @Transactional(readOnly = true)
    public Map<UUID, LocalDate> completionDates() {
        return rewards.completionDates(time.zone());
    }

    @Transactional(readOnly = true)
    public GamificationView summary() {
        var raw = calculate();
        var earned = achievements.earned();
        var badges = raw
            .achievements()
            .stream()
            .map(a ->
                earned.contains(a.id())
                    ? new GamificationView.Achievement(a.id(), a.title(), a.description(), a.target(), a.target(), true)
                    : a
            )
            .toList();
        return new GamificationView(
            raw.points(),
            raw.level(),
            raw.levelProgress(),
            raw.nextLevelPoints(),
            raw.completedTasks(),
            raw.currentStreak(),
            raw.longestStreak(),
            raw.activeToday(),
            raw.week(),
            badges,
            raw.goalsAchieved()
        );
    }

    @Transactional
    public void captureAchievements(Instant at) {
        accounts.lockCurrent();
        for (var a : calculate().achievements())
            if (a.unlocked() && achievements.record(a.id(), at)) events.publishEvent(
                new NoticeRequested(
                    "achievement:" + a.id(),
                    "ACHIEVEMENT",
                    "Нове досягнення",
                    a.title() + " · " + a.description()
                )
            );
    }

    private GamificationView calculate() {
        var all = rewards.rewards();
        var zone = time.zone();
        var today = time.now().atZone(zone).toLocalDate();
        var completions = all
            .stream()
            .filter(r -> RewardPolicy.isCompletion(r.kind()))
            .toList();
        int goals = (int) all
            .stream()
            .filter(r -> RewardPolicy.GOAL_ACHIEVEMENT.equals(r.kind()))
            .count();
        int goalsOnTime = (int) all
            .stream()
            .filter(r -> RewardPolicy.GOAL_ON_TIME_BONUS.equals(r.kind()))
            .count();
        return GamificationRules.summarize(
            all.stream().mapToLong(RewardDataService.Reward::points).sum(),
            completions.size(),
            completions
                .stream()
                .map(r -> r.completedAt() == null ? null : r.completedAt().atZone(zone).toLocalDate())
                .toList(),
            today,
            profiles.studyDays(CurrentUser.id()),
            goals,
            goalsOnTime
        );
    }
}
