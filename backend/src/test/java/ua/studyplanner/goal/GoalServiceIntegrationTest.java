package ua.studyplanner.goal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.goal.dto.AlignInput;
import ua.studyplanner.goal.dto.GoalInput;
import ua.studyplanner.goal.service.GoalService;
import ua.studyplanner.subject.dto.SubjectInput;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.Priority;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.dto.TaskInput;
import ua.studyplanner.task.service.TaskService;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/studyplanner}?currentSchema=test_goal_service",
        "spring.datasource.username=${TEST_DB_USER:studyplanner}",
        "spring.datasource.password=${TEST_DB_PASSWORD:studyplanner_local}",
        "spring.flyway.schemas=test_goal_service"})
class GoalServiceIntegrationTest extends ua.studyplanner.support.LegacyUserTest {
    static { ua.studyplanner.support.TestDatabase.reset("test_goal_service"); }

    private static final LocalDate GOAL_DUE = LocalDate.of(2026, 12, 12);

    @Autowired GoalService goals;
    @Autowired TaskService tasks;
    @Autowired SubjectService subjects;

    UUID subject;

    @BeforeEach
    void setup() {
        subject = subjects.createSubject(new SubjectInput("Бази даних " + UUID.randomUUID(), "", "#f0623a")).id();
    }

    private UUID goal(String title) {
        return goals.create(subject, new GoalInput(title, "", GOAL_DUE)).id();
    }

    private TaskInput task(String title, TaskStatus status, UUID goalId, LocalDate due) {
        return new TaskInput(title, "", status, Priority.MEDIUM, due, 60, null, null, null, null, null, goalId, null);
    }

    @Test
    void emptyGoalIsNotAchieved() {
        var view = goals.goal(goal("Курсова"));

        assertEquals(0, view.totalTasks());
        assertEquals(0, view.progressPercent());
        assertFalse(view.achieved());
    }

    @Test
    void progressCountsOnlyMainTasks() {
        var goalId = goal("Курсова");
        var main = tasks.createTask(subject, null, task("Сутності", TaskStatus.DONE, goalId, null));
        tasks.createTask(subject, null, task("ER-діаграма", TaskStatus.TODO, goalId, null));
        tasks.createTask(subject, main.id(), task("Підзадача", TaskStatus.TODO, null, null));

        var view = goals.goal(goalId);

        assertEquals(2, view.totalTasks());
        assertEquals(1, view.doneTasks());
        assertEquals(50, view.progressPercent());
        assertFalse(view.achieved());
    }

    @Test
    void goalIsAchievedWhenAllMainTasksAreDone() {
        var goalId = goal("Лабораторні");
        var a = tasks.createTask(subject, null, task("Лаб 1", TaskStatus.TODO, goalId, null));
        tasks.createTask(subject, null, task("Лаб 2", TaskStatus.DONE, goalId, null));

        tasks.updateStatus(a.id(), TaskStatus.DONE);

        assertTrue(goals.goal(goalId).achieved());
        assertEquals(100, goals.goal(goalId).progressPercent());
    }

    @Test
    void subtaskCannotBeLinkedToGoalDirectly() {
        var goalId = goal("Курсова");
        var parent = tasks.createTask(subject, null, task("Курсова", TaskStatus.TODO, null, null));

        assertThrows(BusinessRuleException.class,
                () -> tasks.createTask(subject, parent.id(), task("Крок", TaskStatus.TODO, goalId, null)));
    }

    @Test
    void goalFromAnotherSubjectIsRejected() {
        var goalId = goal("Курсова");
        var other = subjects.createSubject(new SubjectInput("Англійська " + UUID.randomUUID(), "", "#e8a33d")).id();

        assertThrows(BusinessRuleException.class,
                () -> tasks.createTask(other, null, task("Essay", TaskStatus.TODO, goalId, null)));
    }

    @Test
    void archivedGoalAcceptsNoNewTasksUntilReopened() {
        var goalId = goal("Модульна");
        assertTrue(goals.archive(goalId).archived());

        assertThrows(BusinessRuleException.class,
                () -> tasks.createTask(subject, null, task("Підготовка", TaskStatus.TODO, goalId, null)));

        assertFalse(goals.reopen(goalId).archived());
        assertDoesNotThrow(() -> tasks.createTask(subject, null, task("Підготовка", TaskStatus.TODO, goalId, null)));
    }

    @Test
    void alignMovesLateTasksToGoalDate() {
        var goalId = goal("Курсова");
        var late = tasks.createTask(subject, null, task("Записка", TaskStatus.TODO, goalId, GOAL_DUE.plusDays(5)));

        goals.align(goalId, new AlignInput(AlignInput.Mode.TASKS_TO_GOAL));

        var moved = tasks.tasks(subject).stream().filter(t -> t.id().equals(late.id())).findFirst().orElseThrow();
        assertEquals(GOAL_DUE, moved.dueDate());
    }

    @Test
    void alignCanMoveGoalToLatestTaskDeadline() {
        var goalId = goal("Курсова");
        tasks.createTask(subject, null, task("Записка", TaskStatus.TODO, goalId, GOAL_DUE.plusDays(3)));
        tasks.createTask(subject, null, task("Захист", TaskStatus.TODO, goalId, GOAL_DUE.plusDays(7)));

        var view = goals.align(goalId, new AlignInput(AlignInput.Mode.GOAL_TO_TASKS));

        assertEquals(GOAL_DUE.plusDays(7), view.dueDate());
    }

    @Test
    void alignWithoutConflictsIsRejected() {
        var goalId = goal("Курсова");
        tasks.createTask(subject, null, task("Вчасно", TaskStatus.TODO, goalId, GOAL_DUE.minusDays(1)));

        assertThrows(BusinessRuleException.class,
                () -> goals.align(goalId, new AlignInput(AlignInput.Mode.TASKS_TO_GOAL)));
    }

    @Test
    void unknownGoalIsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> goals.goal(UUID.randomUUID()));
    }
}
