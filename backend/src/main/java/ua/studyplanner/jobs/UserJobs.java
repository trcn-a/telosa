package ua.studyplanner.jobs;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.classroom.service.ClassroomService;
import ua.studyplanner.googlecalendar.service.GoogleCalendarService;
import ua.studyplanner.notification.service.ReminderService;
import ua.studyplanner.planning.service.PlanningService;

@Component
public class UserJobs {

    private static final Logger log = LoggerFactory.getLogger(UserJobs.class);

    private final AccountAccess users;
    private final PlanningService planning;
    private final GoogleCalendarService google;
    private final ReminderService reminders;
    private final ClassroomService classroom;

    public UserJobs(
        AccountAccess users,
        PlanningService planning,
        GoogleCalendarService google,
        ReminderService reminders,
        ClassroomService classroom
    ) {
        this.users = users;
        this.planning = planning;
        this.google = google;
        this.reminders = reminders;
        this.classroom = classroom;
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 15000)
    public void tick() {
        for (var user : users.activeUsers())
            CurrentUser.runAs(user, () -> {
                safely("Calendar refresh", user, google::sync);
                safely("Classroom sync", user, classroom::syncIfDue);
                safely("Planning or reminders", user, () -> {
                    planning.refreshAutomatically();
                    reminders.generate();
                });
            });
    }

    private static void safely(String step, UUID user, Runnable work) {
        try {
            work.run();
        } catch (Exception e) {
            log.warn("{} failed for user {}", step, user);
        }
    }
}
