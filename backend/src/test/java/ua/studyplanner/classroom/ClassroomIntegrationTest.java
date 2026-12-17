package ua.studyplanner.classroom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountService;
import ua.studyplanner.classroom.dto.CourseInput;
import ua.studyplanner.classroom.integration.ClassroomClient;
import ua.studyplanner.classroom.service.ClassroomService;
import ua.studyplanner.classroom.service.ClassroomStore;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.jobs.UserJobs;
import ua.studyplanner.task.domain.Task;
import ua.studyplanner.task.repository.TaskRepository;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/studyplanner}?currentSchema=test_classroom",
        "spring.datasource.username=${TEST_DB_USER:studyplanner}",
        "spring.datasource.password=${TEST_DB_PASSWORD:studyplanner_local}",
        "spring.flyway.schemas=test_classroom",
        "google.calendar.client-id=client",
        "google.calendar.client-secret=secret",
        "google.calendar.encryption-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="})
class ClassroomIntegrationTest {
    static { ua.studyplanner.support.TestDatabase.reset("test_classroom"); }

    @MockitoBean ClassroomClient client;
    @MockitoBean UserJobs jobs;
    @Autowired AccountService accounts;
    @Autowired ClassroomService classroom;
    @Autowired ClassroomStore store;
    @Autowired TaskRepository tasks;
    @Autowired JdbcTemplate db;

    private static Map<String, Object> work(String id, String title, int day) {
        return Map.of("id", id, "title", title, "alternateLink", "https://classroom.google.com/c/" + id,
                "dueDate", Map.of("year", 2030, "month", 3, "day", day),
                "dueTime", Map.of("hours", 22, "minutes", 30));
    }

    private void asNewUser(Runnable test) {
        UUID user = accounts.register(UUID.randomUUID() + "@example.com", "Student", "long-password-123", "").id();
        CurrentUser.runAs(user, test);
    }

    private UUID connectCourse() {
        when(client.exchange("code", "verifier")).thenReturn(Map.of("refresh_token", "refresh", "access_token", "access"));
        when(client.courses(anyString())).thenReturn(List.of(
                new ClassroomClient.Course("c1", "Бази даних", "ІА-51", "https://classroom.google.com/c/c1")));
        when(client.accessToken(anyString())).thenReturn("access");
        classroom.connect("code", "verifier");
        var course = classroom.status().courses().getFirst();
        classroom.configure(course.id(), new CourseInput(true, null, true));
        return course.id();
    }

    private Task imported(UUID course, String externalId) {
        return tasks.findByCourses(List.of(course)).stream()
                .filter(t -> t.getExternalId().equals(externalId)).findFirst().orElseThrow();
    }

    @Test
    void connectionStoresEncryptedTokenAndCreatesSubjectForCourse() {
        asNewUser(() -> {
            var course = connectCourse();
            var status = classroom.status();
            assertTrue(status.connected());
            assertNotEquals("refresh", store.connection().orElseThrow().getRefreshToken());
            var view = status.courses().getFirst();
            assertEquals(course, view.id());
            assertTrue(view.selected());
            assertEquals("Бази даних", db.queryForObject("SELECT name FROM subjects WHERE id=?", String.class, view.subjectId()));
        });
    }

    @Test
    void syncImportsUpdatesHidesAndRestoresCourseWork() {
        asNewUser(() -> {
            var course = connectCourse();
            when(client.courseWork("access", "c1")).thenReturn(List.of(work("w1", "Лабораторна 1", 10), work("w2", "Лабораторна 2", 17)));
            when(client.submissions("access", "c1")).thenReturn(Map.of("w1", "TURNED_IN"));
            var first = classroom.syncNow();
            assertNull(first.error());
            assertEquals(2, first.created());
            var w1 = imported(course, "w1");
            assertEquals(LocalDate.of(2030, 3, 11), w1.getDueDate(), "22:30 UTC – це вже наступна доба за Києвом");
            assertEquals("TURNED_IN", w1.getSubmissionState());

            when(client.courseWork("access", "c1")).thenReturn(List.of(work("w1", "Лабораторна 1: нова версія", 10)));
            var second = classroom.syncNow();
            assertEquals(1, second.updated());
            assertEquals(1, second.unavailable());
            assertEquals("Лабораторна 1: нова версія", imported(course, "w1").getTitle());
            assertFalse(imported(course, "w2").isSourceAvailable());

            when(client.courseWork("access", "c1")).thenReturn(List.of(work("w1", "Лабораторна 1: нова версія", 10), work("w2", "Лабораторна 2", 17)));
            var third = classroom.syncNow();
            assertEquals(1, third.restored());
            assertTrue(imported(course, "w2").isSourceAvailable());
            assertEquals(3, db.queryForObject("SELECT COUNT(*) FROM notifications WHERE user_id=? AND event_key LIKE 'classroom-sync:%'",
                    Integer.class, CurrentUser.id()));
        });
    }

    @Test
    void failedSyncKeepsImportedTasksAndHidesProviderResponse() {
        asNewUser(() -> {
            var course = connectCourse();
            when(client.courseWork("access", "c1")).thenReturn(List.of(work("w1", "Лабораторна 1", 10)));
            when(client.submissions("access", "c1")).thenReturn(Map.of());
            classroom.syncNow();
            when(client.accessToken(anyString())).thenThrow(new IllegalStateException("private-provider-response"));
            var failed = classroom.syncNow();
            assertTrue(failed.error().contains("Раніше імпортовані завдання збережено"));
            assertFalse(store.connection().orElseThrow().getError().contains("private-provider-response"));
            assertTrue(imported(course, "w1").isSourceAvailable());
        });
    }

    @Test
    void connectionWithoutRefreshTokenIsRejected() {
        asNewUser(() -> {
            when(client.exchange("code", "verifier")).thenReturn(Map.of("access_token", "access"));
            assertThrows(BusinessRuleException.class, () -> classroom.connect("code", "verifier"));
            assertFalse(classroom.status().connected());
            verify(client, never()).courses(anyString());
        });
    }
}
