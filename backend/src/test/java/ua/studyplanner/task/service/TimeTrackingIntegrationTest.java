package ua.studyplanner.task.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.subject.dto.SubjectInput;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.Priority;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.dto.ManualTimeInput;
import ua.studyplanner.task.dto.TaskInput;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/studyplanner}?currentSchema=test_timetracking",
        "spring.datasource.username=${TEST_DB_USER:studyplanner}",
        "spring.datasource.password=${TEST_DB_PASSWORD:studyplanner_local}",
        "spring.flyway.schemas=test_timetracking"})
class TimeTrackingIntegrationTest extends ua.studyplanner.support.LegacyUserTest {
    static { ua.studyplanner.support.TestDatabase.reset("test_timetracking"); }

    @Autowired TaskService tasks;
    @Autowired TimeTrackingService timers;
    @Autowired SubjectService subjects;
    @Autowired JdbcTemplate db;

    UUID subject;

    @BeforeEach
    void setup() {
        db.update("DELETE FROM study_sessions");
        subject = subjects.createSubject(new SubjectInput("Алгоритми " + UUID.randomUUID(), "", "#6b5bd2")).id();
    }

    private UUID newTask(String title) {
        return tasks.createTask(subject, null,
                new TaskInput(title, "", TaskStatus.TODO, Priority.MEDIUM, null, 60, null, null)).id();
    }

    @Test
    void startingTimerMovesTaskToInProgress() {
        var task = newTask("Практична");

        var view = timers.startTimer(task);

        assertEquals(TaskStatus.IN_PROGRESS, view.status());
        assertNotNull(view.timerStartedAt());
    }

    @Test
    void onlyOneTimerCanRunAtATime() {
        var first = newTask("Перша");
        var second = newTask("Друга");
        timers.startTimer(first);

        assertThrows(BusinessRuleException.class, () -> timers.startTimer(second));
    }

    @Test
    void stoppingTimerRecordsAtLeastOneMinute() {
        var task = newTask("Конспект");
        timers.startTimer(task);

        var view = timers.stopTimer(task);

        assertNull(view.timerStartedAt());
        assertEquals(1, view.actualMinutes());
        assertEquals(1, timers.entries(task).size());
    }

    @Test
    void stoppingWithoutRunningTimerIsRejected() {
        var task = newTask("Без таймера");

        assertThrows(BusinessRuleException.class, () -> timers.stopTimer(task));
    }

    @Test
    void manualEntriesAddUpAndCanBeDeleted() {
        var task = newTask("Лабораторна");
        timers.logManual(task, new ManualTimeInput(40, LocalDate.of(2026, 11, 18)));
        var view = timers.logManual(task, new ManualTimeInput(35, LocalDate.of(2026, 11, 19)));
        assertEquals(75, view.actualMinutes());

        var entry = timers.entries(task).getFirst();
        var after = timers.deleteEntry(entry.id());

        assertTrue(after.actualMinutes() == 40 || after.actualMinutes() == 35);
    }

    @Test
    void completedTaskCannotStartTimer() {
        var task = newTask("Готово");
        tasks.updateStatus(task, TaskStatus.DONE);

        assertThrows(BusinessRuleException.class, () -> timers.startTimer(task));
    }

    @Test
    void completingTaskStopsItsRunningTimer() {
        var task = newTask("Есе");
        timers.startTimer(task);

        var done = tasks.updateStatus(task, TaskStatus.DONE);

        assertNull(done.timerStartedAt());
        assertDoesNotThrow(() -> timers.startTimer(newTask("Наступна")), "інший таймер можна запустити одразу");
    }
}
