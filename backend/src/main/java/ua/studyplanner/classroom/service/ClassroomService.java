package ua.studyplanner.classroom.service;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import ua.studyplanner.classroom.config.ClassroomConfig;
import ua.studyplanner.classroom.dto.*;
import ua.studyplanner.classroom.integration.ClassroomClient;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.googlecalendar.integration.TokenCipher;

@Service
public class ClassroomService {

    public record Status(
        boolean configured,
        boolean connected,
        boolean autoSync,
        Instant lastSync,
        String lastResult,
        String error,
        List<CourseView> courses
    ) {}

    private final ClassroomConfig config;
    private final ClassroomClient client;
    private final TokenCipher cipher;
    private final ClassroomStore store;

    public ClassroomService(ClassroomConfig config, ClassroomClient client, TokenCipher cipher, ClassroomStore store) {
        this.config = config;
        this.client = client;
        this.cipher = cipher;
        this.store = store;
    }

    public Status status() {
        var c = store.connection();
        return new Status(
            config.configured(),
            c.isPresent(),
            c.map(x -> x.isAutoSync()).orElse(false),
            c.map(x -> x.getLastSync()).orElse(null),
            c.map(x -> x.getLastResult()).orElse(null),
            c.map(x -> x.getError()).orElse(null),
            c.isPresent() ? store.courseViews() : List.of()
        );
    }

    public void connect(String code, String verifier) {
        var tokens = client.exchange(code, verifier);
        String refresh = (String) tokens.get("refresh_token");
        if (refresh == null || refresh.isBlank()) throw new BusinessRuleException(
            "Google не надав фоновий доступ. Підключіть Classroom повторно."
        );
        store.connect(cipher.encrypt(refresh));
        store.mergeCourses(client.courses((String) tokens.get("access_token")));
    }

    public void disconnect() {
        store.disconnect();
    }

    public Status refreshCourses() {
        var c = store.connection().orElseThrow(() -> new BusinessRuleException("Google Classroom не підключено"));
        store.mergeCourses(client.courses(client.accessToken(cipher.decrypt(c.getRefreshToken()))));
        return status();
    }

    public CourseView configure(UUID courseId, CourseInput input) {
        return store.configure(courseId, input);
    }

    public synchronized SyncResult syncNow() {
        return run(true, true);
    }

    public synchronized void syncIfDue() {
        var c = store.connection();
        if (c.isEmpty() || !c.get().isAutoSync() || !config.configured()) return;
        var last = c.get().getLastAttempt();
        if (last != null && Duration.between(last, Instant.now()).toMinutes() < config.syncIntervalMinutes()) return;
        run(false, false);
    }

    private SyncResult run(boolean manual, boolean notify) {
        if (!config.configured()) {
            if (manual) throw new BusinessRuleException("Підключення Google Classroom ще не налаштоване на сервері.");
            return SyncResult.failed("Не налаштовано");
        }
        var c = store.connection();
        if (c.isEmpty()) {
            if (manual) throw new BusinessRuleException("Google Classroom не підключено");
            return SyncResult.failed("Не підключено");
        }
        var connection = c.get();
        try {
            String access = client.accessToken(cipher.decrypt(connection.getRefreshToken()));
            store.mergeCourses(client.courses(access));
            int created = 0,
                updated = 0,
                restored = 0,
                unavailable = 0,
                count = 0;
            for (var course : store.selectedCourses()) {
                var work = client.courseWork(access, course.getExternalId());
                var submissions = client.submissions(access, course.getExternalId());
                var r = store.applyCourse(course.getId(), work, submissions);
                created += r[0];
                updated += r[1];
                restored += r[2];
                unavailable += r[3];
                count++;
            }
            var result = new SyncResult(count, created, updated, restored, unavailable, null);
            store.result(connection.getRevision(), result, notify);
            return result;
        } catch (Exception e) {
            var failed = SyncResult.failed(
                "Не вдалося синхронізувати Google Classroom. Раніше імпортовані завдання збережено. Перевірте з’єднання або підключіть Classroom повторно."
            );
            store.result(connection.getRevision(), failed, notify);
            return failed;
        }
    }
}
