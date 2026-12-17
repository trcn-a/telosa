package ua.studyplanner.recommendation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountService;
import ua.studyplanner.jobs.UserJobs;
import ua.studyplanner.planning.dto.*;
import ua.studyplanner.planning.service.PlanningService;
import ua.studyplanner.recommendation.dto.Recommendation;
import ua.studyplanner.recommendation.service.RecommendationService;
import ua.studyplanner.subject.dto.SubjectInput;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.*;
import ua.studyplanner.task.dto.TaskInput;
import ua.studyplanner.task.service.TaskService;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/studyplanner}?currentSchema=test_recommendation",
        "spring.datasource.username=${TEST_DB_USER:studyplanner}",
        "spring.datasource.password=${TEST_DB_PASSWORD:studyplanner_local}",
        "spring.flyway.schemas=test_recommendation"})
class RecommendationServiceIntegrationTest {
    static { ua.studyplanner.support.TestDatabase.reset("test_recommendation"); }

    static final ZoneId KYIV = ZoneId.of("Europe/Kyiv");
    static final LocalDate MONDAY = LocalDate.now(KYIV).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    static final AdjustableClock CLOCK = new AdjustableClock();

    static final class AdjustableClock extends Clock {
        private Instant now;

        void set(LocalTime time) { now = MONDAY.atTime(time).atZone(KYIV).toInstant(); }
        @Override public Instant instant() { return now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
    }

    @TestBean Clock clock;
    @MockitoBean UserJobs jobs;
    @Autowired AccountService accounts;
    @Autowired SubjectService subjects;
    @Autowired TaskService tasks;
    @Autowired PlanningService planning;
    @Autowired RecommendationService recommendations;

    static Clock clock() {
        return CLOCK;
    }

    private void asNewUser(Runnable test) {
        CLOCK.set(LocalTime.of(10, 0));
        UUID user = accounts.register(UUID.randomUUID() + "@example.com", "Student", "long-password-123", "").id();
        CurrentUser.runAs(user, test);
    }

    private UUID task(UUID subject, UUID parent, String title, Priority priority, int dueInDays) {
        return tasks.createTask(subject, parent, new TaskInput(title, "", TaskStatus.TODO, priority,
                MONDAY.plusDays(dueInDays), 60, null, null)).id();
    }

    private void studyOn(int dayOfWeek, int from, int to) {
        planning.saveSettings(new Settings("Europe/Kyiv", true, 14, 60,
                List.of(new Availability(dayOfWeek, LocalTime.of(from, 0), LocalTime.of(to, 0)))));
    }

    @Test
    void urgentHighPriorityTaskComesFirstAndEveryChoiceIsExplained() {
        asNewUser(() -> {
            var subject = subjects.createSubject(new SubjectInput("Алгоритми", "", "#81583d")).id();
            studyOn(2, 15, 18);
            task(subject, null, "Конспект", Priority.LOW, 10);
            var urgent = task(subject, null, "Лабораторна до завтра", Priority.HIGH, 1);
            task(subject, null, "Практична", Priority.MEDIUM, 5);
            task(subject, null, "Реферат", Priority.LOW, 20);
            var done = task(subject, null, "Виконане", Priority.HIGH, 1);
            tasks.updateStatus(done, TaskStatus.DONE);
            var report = recommendations.now();
            assertTrue(report.outsideStudyHours());
            assertEquals(urgent, report.items().getFirst().taskId());
            assertTrue(report.items().size() <= 3);
            assertTrue(report.items().stream().noneMatch(r -> r.taskId().equals(done)));
            assertTrue(report.items().stream().allMatch(r -> !r.reasons().isEmpty()));
            assertEquals(1.0, report.weights().stream().mapToDouble(Recommendation.Criterion::weight).sum(), 1e-9);
        });
    }

    @Test
    void plannedSessionHappeningNowIsRecommendedFirst() {
        asNewUser(() -> {
            var subject = subjects.createSubject(new SubjectInput("Бази даних", "", "#81583d")).id();
            CLOCK.set(LocalTime.of(9, 40));
            var planned = task(subject, null, "Курсова", Priority.MEDIUM, 2);
            task(subject, null, "Тест", Priority.HIGH, 6);
            studyOn(1, 10, 12);
            CLOCK.set(LocalTime.of(10, 20));
            var report = recommendations.now();
            var first = report.items().getFirst();
            assertFalse(report.outsideStudyHours());
            assertEquals(planned, first.taskId());
            assertTrue(first.current());
            assertTrue(first.reasons().stream().anyMatch(r -> r.contains("10:00")));
        });
    }

    @Test
    void parentWithOpenSubtasksIsReplacedBySubtask() {
        asNewUser(() -> {
            var subject = subjects.createSubject(new SubjectInput("Архітектура", "", "#81583d")).id();
            studyOn(3, 15, 18);
            var parent = task(subject, null, "Курсовий проєкт", Priority.HIGH, 3);
            var child = task(subject, parent, "Діаграма компонентів", Priority.HIGH, 3);
            var ids = recommendations.now().items().stream().map(Recommendation::taskId).toList();
            assertTrue(ids.contains(child));
            assertFalse(ids.contains(parent));
        });
    }
}
