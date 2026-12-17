package ua.studyplanner.testdata;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/studyplanner}?currentSchema=test_testdata_seed",
        "spring.datasource.username=${TEST_DB_USER:studyplanner}",
        "spring.datasource.password=${TEST_DB_PASSWORD:studyplanner_local}",
        "spring.flyway.schemas=test_testdata_seed",
        "spring.flyway.locations=classpath:db/migration,classpath:db/testdata"})
class TestDataSeedTest {
    static { ua.studyplanner.support.TestDatabase.reset("test_testdata_seed"); }

    @Autowired JdbcTemplate db;

    private int count(String sql) { return db.queryForObject(sql, Integer.class); }

    @Test
    void seedCreatesTestAccountWithStudyHistory() {
        assertEquals(1, count("SELECT COUNT(*) FROM app_users WHERE email='test@telosa.app'"));
        assertEquals(6, count("SELECT COUNT(*) FROM subjects s JOIN app_users u ON u.id=s.user_id WHERE u.email='test@telosa.app'"));
        assertTrue(count("SELECT COUNT(*) FROM tasks t JOIN task_prediction_snapshots p ON p.task_id=t.id WHERE t.status='DONE' AND p.prediction_snapshot") >= 8,
                "достатньо виконаних завдань для персональної моделі прогнозу");
        assertEquals(0, count("SELECT COUNT(*) FROM study_sessions a JOIN study_sessions b ON a.id<b.id "
                + "AND a.starts_at<b.ends_at AND b.starts_at<a.ends_at"), "сесії не перетинаються");
        assertTrue(count("SELECT COUNT(*) FROM calendar_events") > 0);
    }

    @Test
    void historyIsMovedToCurrentWeek() {
        assertEquals(0, count("SELECT COUNT(*) FROM study_sessions WHERE status='COMPLETED' AND ends_at > now()"),
                "виконані сесії не можуть бути в майбутньому");
        assertEquals(1, count("SELECT CASE WHEN max(ends_at) > now() - interval '8 days' THEN 1 ELSE 0 END "
                + "FROM study_sessions WHERE status='COMPLETED'"), "остання активність – на поточному тижні");
        assertEquals(1, count("SELECT CASE WHEN max(due_date) > current_date THEN 1 ELSE 0 END FROM tasks WHERE status<>'DONE'"),
                "є завдання з дедлайном у майбутньому");
    }
}
