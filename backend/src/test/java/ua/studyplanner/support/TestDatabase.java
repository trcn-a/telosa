package ua.studyplanner.support;

import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.sql.DriverManager;
import java.sql.SQLException;

public final class TestDatabase {
    public static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/studyplanner";
    private TestDatabase() {}

    public static String url() { return env("TEST_DB_URL", DEFAULT_URL); }
    public static String user() { return env("TEST_DB_USER", "studyplanner"); }
    public static String password() { return env("TEST_DB_PASSWORD", "studyplanner_local"); }

    public static void reset(String schema) {
        requireSafeName(schema);
        try (var c = DriverManager.getConnection(url(), user(), password());
             var st = c.createStatement()) {
            st.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            st.execute("CREATE SCHEMA " + schema);
        } catch (SQLException e) {
            throw new IllegalStateException("PostgreSQL для тестів недоступний (" + url() + "). "
                    + "Запустіть БД командою `docker compose up -d --wait db`.", e);
        }
    }

    public static SingleConnectionDataSource dataSource(String schema) {
        reset(schema);
        var separator = url().contains("?") ? "&" : "?";
        return new SingleConnectionDataSource(url() + separator + "currentSchema=" + schema, user(), password(), true);
    }

    private static void requireSafeName(String schema) {
        if (!schema.matches("test_[a-z0-9_]{1,40}"))
            throw new IllegalArgumentException("Назва тестової схеми має починатися з test_");
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
