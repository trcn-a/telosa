package ua.studyplanner.task.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.subject.dto.SubjectInput;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.PlanningTimeSource;
import ua.studyplanner.task.domain.Priority;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.dto.ManualTimeInput;
import ua.studyplanner.task.dto.TaskInput;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/studyplanner}?currentSchema=test_tasks",
        "spring.datasource.username=${TEST_DB_USER:studyplanner}",
        "spring.datasource.password=${TEST_DB_PASSWORD:studyplanner_local}",
        "spring.flyway.schemas=test_tasks"})
class TaskServiceIntegrationTest extends ua.studyplanner.support.LegacyUserTest {
    static { ua.studyplanner.support.TestDatabase.reset("test_tasks"); }

    @Autowired TaskService tasks;
    @Autowired SubjectService subjects;
    @Autowired TimeTrackingService timers;

    UUID subject;

    @BeforeEach
    void setup() {
        subject = subjects.createSubject(new SubjectInput("Бази даних " + UUID.randomUUID(), "", "#f0623a")).id();
    }

    private static TaskInput input(String title, TaskStatus status) {
        return new TaskInput(title, "", status, Priority.MEDIUM, LocalDate.of(2026, 12, 10), 60, null, null);
    }

    @Test
    void createsTaskWithSubtaskInSameSubject() {
        var parent = tasks.createTask(subject, null, input("Курсова", TaskStatus.TODO));
        var child = tasks.createTask(subject, parent.id(), input("ER-діаграма", TaskStatus.TODO));

        var all = tasks.tasks(subject);
        assertEquals(2, all.size());
        assertEquals(parent.id(), child.parentTaskId());
        assertEquals(subject, child.subjectId());
        assertNotNull(parent.characteristicsCapturedAt(), "характеристики фіксуються під час створення");
    }

    @Test
    void secondLevelSubtaskIsRejected() {
        var parent = tasks.createTask(subject, null, input("Курсова", TaskStatus.TODO));
        var child = tasks.createTask(subject, parent.id(), input("Розділ", TaskStatus.TODO));

        var error = assertThrows(BusinessRuleException.class,
                () -> tasks.createTask(subject, child.id(), input("Підрозділ", TaskStatus.TODO)));
        assertTrue(error.getMessage().contains("один рівень"));
    }

    @Test
    void subtaskMustBelongToParentSubject() {
        var other = subjects.createSubject(new SubjectInput("Алгоритми " + UUID.randomUUID(), "", "#6b5bd2")).id();
        var parent = tasks.createTask(subject, null, input("Курсова", TaskStatus.TODO));

        assertThrows(BusinessRuleException.class,
                () -> tasks.createTask(other, parent.id(), input("Чужа підзадача", TaskStatus.TODO)));
    }

    @Test
    void userEstimatePlanningRequiresMinutes() {
        var noMinutes = new TaskInput("Есе", "", TaskStatus.TODO, Priority.LOW, null, null, null, null,
                PlanningTimeSource.USER_ESTIMATE);

        assertThrows(BusinessRuleException.class, () -> tasks.createTask(subject, null, noMinutes));
    }

    @Test
    void deletingParentRemovesItsSubtasks() {
        var parent = tasks.createTask(subject, null, input("Курсова", TaskStatus.TODO));
        tasks.createTask(subject, parent.id(), input("Крок 1", TaskStatus.TODO));
        tasks.createTask(subject, parent.id(), input("Крок 2", TaskStatus.DONE));

        tasks.deleteTask(parent.id());

        assertTrue(tasks.tasks(subject).isEmpty());
    }

    @Test
    void unknownTaskIsReportedAsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> tasks.updateStatus(UUID.randomUUID(), TaskStatus.DONE));
        assertThrows(ResourceNotFoundException.class, () -> tasks.deleteTask(UUID.randomUUID()));
    }

    @Test
    void statusChangeIsSavedAndTitleIsTrimmed() {
        var task = tasks.createTask(subject, null, input("  Лабораторна 4  ", TaskStatus.TODO));

        var done = tasks.updateStatus(task.id(), TaskStatus.DONE);

        assertEquals("Лабораторна 4", done.title());
        assertEquals(TaskStatus.DONE, done.status());
    }

    @Test
    void completedTaskWithLoggedTimeBecomesPredictionSample() {
        var task = tasks.createTask(subject, null, input("Практична", TaskStatus.TODO));
        timers.logManual(task.id(), new ManualTimeInput(75, LocalDate.of(2026, 11, 20)));
        tasks.updateStatus(task.id(), TaskStatus.DONE);

        var sample = tasks.samples().stream().filter(s -> s.id().equals(task.id())).findFirst().orElseThrow();
        assertEquals(TaskStatus.DONE, sample.status());
        assertEquals(75, sample.actualMinutes());
    }

    @Test
    void characteristicsCannotBeCapturedTwice() {
        var task = tasks.createTask(subject, null, input("Конспект", TaskStatus.TODO));

        assertThrows(BusinessRuleException.class, () -> tasks.captureCharacteristics(task.id()));
    }
}
