package ua.studyplanner.classroom.controllers;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.classroom.config.ClassroomConfig;
import ua.studyplanner.classroom.dto.*;
import ua.studyplanner.classroom.integration.ClassroomClient;
import ua.studyplanner.classroom.service.ClassroomService;
import ua.studyplanner.common.exception.BusinessRuleException;

@RestController
@RequestMapping("/api/classroom")
public class ClassroomController {

    private record Attempt(String state, String verifier, long expires, UUID userId) {}

    private final ClassroomService service;
    private final ClassroomConfig config;
    private final ClassroomClient client;

    public ClassroomController(ClassroomService service, ClassroomConfig config, ClassroomClient client) {
        this.service = service;
        this.config = config;
        this.client = client;
    }

    @GetMapping
    public ClassroomService.Status status() {
        return service.status();
    }

    @PostMapping(value = "/connect", headers = "X-StudyPlanner=1")
    public Map<String, String> connect(HttpSession session) throws Exception {
        if (!config.configured()) throw new BusinessRuleException(
            "Підключення Google Classroom ще не налаштоване на сервері."
        );
        String state = random(),
            verifier = random();
        session.setAttribute(
            "classroomAttempt",
            new Attempt(state, verifier, System.currentTimeMillis() + 600000, CurrentUser.id())
        );
        String challenge = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
        return Map.of("url", client.authorizationUrl(state, challenge));
    }

    @GetMapping("/callback")
    public ResponseEntity<Void> callback(
        @RequestParam(required = false) String state,
        @RequestParam(required = false) String code,
        HttpServletRequest request
    ) {
        HttpSession session = request.getSession(false);
        Attempt attempt = null;
        if (session != null) synchronized (session) {
            attempt = (Attempt) session.getAttribute("classroomAttempt");
            session.removeAttribute("classroomAttempt");
        }
        boolean valid =
            attempt != null &&
            attempt.userId().equals(CurrentUser.id()) &&
            attempt.expires() > System.currentTimeMillis() &&
            state != null &&
            MessageDigest.isEqual(
                attempt.state().getBytes(StandardCharsets.UTF_8),
                state.getBytes(StandardCharsets.UTF_8)
            );
        if (!valid || code == null) return redirect("error");
        try {
            service.connect(code, attempt.verifier());
            return redirect("connected");
        } catch (Exception e) {
            return redirect("error");
        }
    }

    @PostMapping(value = "/courses/refresh", headers = "X-StudyPlanner=1")
    public ClassroomService.Status refresh() {
        return service.refreshCourses();
    }

    @PutMapping(value = "/courses/{id}", headers = "X-StudyPlanner=1")
    public CourseView configure(@PathVariable UUID id, @Valid @RequestBody CourseInput input) {
        return service.configure(id, input);
    }

    @PostMapping(value = "/sync", headers = "X-StudyPlanner=1")
    public SyncResult sync() {
        return service.syncNow();
    }

    @DeleteMapping(headers = "X-StudyPlanner=1")
    public ClassroomService.Status disconnect() {
        service.disconnect();
        return service.status();
    }

    private ResponseEntity<Void> redirect(String result) {
        return ResponseEntity.status(303)
            .header("Location", config.frontendUrl() + "?classroom=" + result)
            .build();
    }

    private static String random() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
