package ua.studyplanner.subject;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountService;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.gamification.service.GamificationService;
import ua.studyplanner.goal.dto.GoalInput;
import ua.studyplanner.goal.service.GoalService;
import ua.studyplanner.subject.dto.SubjectInput;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.PlanningTimeSource;
import ua.studyplanner.task.domain.Priority;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.dto.ManualTimeInput;
import ua.studyplanner.task.dto.TaskInput;
import ua.studyplanner.task.service.TaskService;
import ua.studyplanner.task.service.TimeTrackingService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/studyplanner}?currentSchema=test_subjects",
        "spring.datasource.username=${TEST_DB_USER:studyplanner}",
        "spring.datasource.password=${TEST_DB_PASSWORD:studyplanner_local}",
        "spring.flyway.schemas=test_subjects"})
class SubjectServiceIntegrationTest extends ua.studyplanner.support.LegacyUserTest {
    static { ua.studyplanner.support.TestDatabase.reset("test_subjects"); }

    @Autowired SubjectService subjects;
    @Autowired TaskService tasks;
    @Autowired GoalService goals;
    @Autowired TimeTrackingService timers;
    @Autowired GamificationService gamification;
    @Autowired AccountService accounts;
    @Autowired JdbcTemplate db;

    private static TaskInput task(String title, UUID goalId) {
        return new TaskInput(title, "", TaskStatus.TODO, Priority.MEDIUM, LocalDate.now().plusDays(7), 60, null, null,
                PlanningTimeSource.USER_ESTIMATE, null, null, goalId, null);
    }

    private int count(String sql, Object... args) {
        return db.queryForObject(sql, Integer.class, args);
    }

    @Test
    void createdSubjectsAreListedInCreationOrder() {
        var first = subjects.createSubject(new SubjectInput("Перший " + UUID.randomUUID(), "", "#f0623a"));
        var second = subjects.createSubject(new SubjectInput("Другий " + UUID.randomUUID(), "Опис", "#2f7a58"));

        var ids = subjects.subjects().stream().map(s -> s.id()).toList();

        assertTrue(ids.indexOf(first.id()) < ids.indexOf(second.id()));
    }

    @Test
    void updateChangesNameDescriptionAndColor() {
        var created = subjects.createSubject(new SubjectInput("Стара назва " + UUID.randomUUID(), "", "#f0623a"));

        var updated = subjects.updateSubject(created.id(), new SubjectInput("Нова назва", "Лабораторні", "#6b5bd2"));

        assertEquals("Нова назва", updated.name());
        assertEquals("Лабораторні", updated.description());
        assertEquals("#6b5bd2", updated.color());
        assertFalse(updated.updatedAt().isBefore(created.updatedAt()));
    }

    @Test
    void unknownSubjectIsNotFound() {
        var missing = UUID.randomUUID();

        assertThrows(ResourceNotFoundException.class,
                () -> subjects.updateSubject(missing, new SubjectInput("X", "", "#000000")));
        assertThrows(ResourceNotFoundException.class, () -> subjects.requireExists(missing));
    }

    @Test
    void deletingSubjectRemovesItsTasksGoalsAndTimeButKeepsPoints() {
        var removed = subjects.createSubject(new SubjectInput("Видалити " + UUID.randomUUID(), "", "#f0623a")).id();
        var kept = subjects.createSubject(new SubjectInput("Залишити " + UUID.randomUUID(), "", "#2f7a58")).id();
        var goal = goals.create(removed, new GoalInput("Захистити лабораторні", "", LocalDate.now().plusDays(10))).id();
        var parent = tasks.createTask(removed, null, task("Лабораторна", goal)).id();
        tasks.createTask(removed, parent, task("Звіт", null));
        var done = tasks.createTask(removed, null, task("Конспект", null)).id();
        timers.logManual(done, new ManualTimeInput(45, LocalDate.now().minusDays(1)));
        tasks.updateStatus(done, TaskStatus.DONE);
        var other = tasks.createTask(kept, null, task("Інше завдання", null)).id();
        long points = gamification.summary().points();

        subjects.deleteSubject(removed);

        assertTrue(subjects.subjects().stream().noneMatch(s -> s.id().equals(removed)));
        assertThrows(ResourceNotFoundException.class, () -> subjects.requireExists(removed));
        assertEquals(0, count("select count(*) from tasks where subject_id = ?", removed));
        assertEquals(0, count("select count(*) from learning_goals where subject_id = ?", removed));
        assertEquals(0, count("select count(*) from study_sessions where task_id = ?", done));
        assertEquals(List.of(other), tasks.tasks(kept).stream().map(t -> t.id()).toList());
        assertTrue(points > 0);
        assertEquals(points, gamification.summary().points());
    }

    @Test
    void deletingSubjectDisablesLinkedClassroomCourse() {
        var subject = subjects.createSubject(new SubjectInput("Classroom " + UUID.randomUUID(), "", "#4285f4")).id();
        var course = UUID.randomUUID();
        db.update("insert into classroom_courses(id, user_id, external_id, name, selected, subject_id) values (?, ?, ?, ?, true, ?)",
                course, CurrentUser.id(), "ext-" + course, "Бази даних", subject);

        subjects.deleteSubject(subject);

        var row = db.queryForMap("select selected, subject_id from classroom_courses where id = ?", course);
        assertEquals(false, row.get("selected"));
        assertNull(row.get("subject_id"));
    }

    @Test
    void onlyOwnerCanDeleteSubject() {
        var subject = subjects.createSubject(new SubjectInput("Чужий " + UUID.randomUUID(), "", "#f0623a")).id();
        var stranger = accounts.register(UUID.randomUUID() + "@example.com", "Student", "long-password-123", "").id();

        CurrentUser.runAs(stranger, () ->
                assertThrows(ResourceNotFoundException.class, () -> subjects.deleteSubject(subject)));

        assertDoesNotThrow(() -> subjects.requireExists(subject));
        assertThrows(ResourceNotFoundException.class, () -> subjects.deleteSubject(UUID.randomUUID()));
    }
}
