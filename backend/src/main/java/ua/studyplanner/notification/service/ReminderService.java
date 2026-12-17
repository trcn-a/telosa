package ua.studyplanner.notification.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.account.service.AccountService;
import ua.studyplanner.common.time.UserTime;
import ua.studyplanner.notification.domain.ReminderRules;
import ua.studyplanner.notification.dto.NoticeRequested;
import ua.studyplanner.planning.service.PlanningSessions;
import ua.studyplanner.task.service.TaskPlanningQueryService;

@Service
public class ReminderService {

    private final AccountService accounts;
    private final AccountAccess access;
    private final PlanningSessions sessions;
    private final TaskPlanningQueryService tasks;
    private final NotificationDataService notifications;
    private final UserTime time;

    public ReminderService(
        AccountService accounts,
        AccountAccess access,
        PlanningSessions sessions,
        TaskPlanningQueryService tasks,
        NotificationDataService notifications,
        UserTime time
    ) {
        this.accounts = accounts;
        this.access = access;
        this.sessions = sessions;
        this.tasks = tasks;
        this.notifications = notifications;
        this.time = time;
    }

    @Transactional
    public void generate() {
        var account = accounts.me();
        List<NoticeRequested> values = account.remindersEnabled()
            ? ReminderRules.pending(
                  tasks.snapshot().tasks(),
                  sessions.planned(),
                  LocalDateTime.ofInstant(time.now(), time.zone()),
                  account.reminderMinutes()
              )
            : List.of();
        access.lockCurrent();
        notifications.retireReminders(values.stream().map(NoticeRequested::key).collect(Collectors.toSet()));
        for (var notice : values) notifications.add(notice);
    }
}
