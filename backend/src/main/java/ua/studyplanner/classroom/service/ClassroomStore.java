package ua.studyplanner.classroom.service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.classroom.domain.*;
import ua.studyplanner.classroom.dto.*;
import ua.studyplanner.classroom.integration.ClassroomClient;
import ua.studyplanner.classroom.repository.*;
import ua.studyplanner.common.exception.BusinessRuleException;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.common.time.UserTime;
import ua.studyplanner.notification.dto.NoticeRequested;
import ua.studyplanner.subject.dto.SubjectDeleting;
import ua.studyplanner.subject.dto.SubjectInput;
import ua.studyplanner.subject.service.SubjectService;
import ua.studyplanner.task.domain.Task;
import ua.studyplanner.task.repository.TaskRepository;

@Service
@Transactional
public class ClassroomStore {

    private final ClassroomConnectionRepository connections;
    private final ClassroomCourseRepository courses;
    private final TaskRepository tasks;
    private final SubjectService subjects;
    private final AccountAccess accounts;
    private final ApplicationEventPublisher events;
    private final UserTime time;

    public ClassroomStore(
        ClassroomConnectionRepository connections,
        ClassroomCourseRepository courses,
        TaskRepository tasks,
        SubjectService subjects,
        AccountAccess accounts,
        ApplicationEventPublisher events,
        UserTime time
    ) {
        this.connections = connections;
        this.courses = courses;
        this.tasks = tasks;
        this.subjects = subjects;
        this.accounts = accounts;
        this.events = events;
        this.time = time;
    }

    private UUID user() {
        return CurrentUser.id();
    }

    @Transactional(readOnly = true)
    public Optional<ClassroomConnection> connection() {
        return connections.findById(user());
    }

    public void connect(String encryptedRefresh) {
        accounts.lockCurrent();
        var c = connections.findById(user()).orElseGet(() -> {
            var n = new ClassroomConnection();
            n.setUserId(user());
            return n;
        });
        c.setRefreshToken(encryptedRefresh);
        c.setRevision(UUID.randomUUID());
        c.setError(null);
        connections.save(c);
    }

    public void disconnect() {
        accounts.lockCurrent();
        connections.deleteById(user());
        for (var t : tasks.findByCourses(
            courses.findByUserIdOrderByNameAsc(user()).stream().map(ClassroomCourse::getId).toList()
        ))
            t.markSourceUnavailable();
        tasks.flush();
        courses.deleteByUserId(user());
    }

    @EventListener
    public void releaseSubject(SubjectDeleting event) {
        for (var course : courses.findBySubjectId(event.subjectId())) {
            course.setSelected(false);
            course.setSubjectId(null);
            courses.save(course);
        }
    }

    @Transactional(readOnly = true)
    public List<CourseView> courseViews() {
        return courses
            .findByUserIdOrderByNameAsc(user())
            .stream()
            .map(c ->
                new CourseView(
                    c.getId(),
                    c.getExternalId(),
                    c.getName(),
                    c.getSection(),
                    c.getUrl(),
                    c.isSelected(),
                    c.getSubjectId(),
                    c.isAvailable()
                )
            )
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ClassroomCourse> selectedCourses() {
        return courses
            .findByUserIdOrderByNameAsc(user())
            .stream()
            .filter(c -> c.isSelected() && c.isAvailable() && c.getSubjectId() != null)
            .toList();
    }

    public void mergeCourses(List<ClassroomClient.Course> remote) {
        accounts.lockCurrent();
        var existing = courses
            .findByUserIdOrderByNameAsc(user())
            .stream()
            .collect(Collectors.toMap(ClassroomCourse::getExternalId, c -> c, (a, b) -> a));
        var seen = new HashSet<String>();
        for (var r : remote) {
            seen.add(r.id());
            var c = existing.get(r.id());
            if (c == null) {
                c = new ClassroomCourse();
                c.setId(UUID.randomUUID());
                c.setUserId(user());
                c.setExternalId(r.id());
            }
            c.setName(ClassroomMapper.title(r.name()));
            c.setSection(r.section() == null ? "" : r.section());
            c.setUrl(ClassroomMapper.url(r.url()));
            c.setAvailable(true);
            courses.save(c);
        }
        for (var c : existing.values())
            if (!seen.contains(c.getExternalId()) && c.isAvailable()) {
                c.setAvailable(false);
                courses.save(c);
            }
    }

    public CourseView configure(UUID courseId, CourseInput input) {
        accounts.lockCurrent();
        var c = courses
            .findByIdAndUserId(courseId, user())
            .orElseThrow(() -> new ResourceNotFoundException("Курс не знайдено"));
        if (!input.selected()) {
            c.setSelected(false);
        } else {
            UUID subjectId = input.subjectId();
            if (input.createSubject()) {
                String name = c.getName().length() > 120 ? c.getName().substring(0, 120) : c.getName();
                subjectId = subjects
                    .createSubject(
                        new SubjectInput(
                            name,
                            "Google Classroom" + (c.getSection().isBlank() ? "" : " · " + c.getSection()),
                            "#4285f4"
                        )
                    )
                    .id();
            } else if (subjectId == null) throw new BusinessRuleException(
                "Оберіть дисципліну для курсу або створіть нову"
            );
            else subjects.requireExists(subjectId);
            if (
                c.getSubjectId() != null &&
                !c.getSubjectId().equals(subjectId) &&
                !tasks.findByCourses(List.of(c.getId())).isEmpty()
            ) throw new BusinessRuleException("Курс уже має імпортовані завдання. Зміна дисципліни не підтримується");
            c.setSubjectId(subjectId);
            c.setSelected(true);
        }
        courses.save(c);
        return new CourseView(
            c.getId(),
            c.getExternalId(),
            c.getName(),
            c.getSection(),
            c.getUrl(),
            c.isSelected(),
            c.getSubjectId(),
            c.isAvailable()
        );
    }

    public int[] applyCourse(UUID courseId, List<Map<String, Object>> work, Map<String, String> submissions) {
        accounts.lockCurrent();
        var course = courses
            .findByIdAndUserId(courseId, user())
            .orElseThrow(() -> new ResourceNotFoundException("Курс не знайдено"));
        if (!course.isSelected() || course.getSubjectId() == null) return new int[4];
        subjects.lockForTaskChange(course.getSubjectId());
        var zone = time.zone();
        var ids = work
            .stream()
            .map(w -> (String) w.get("id"))
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        var known = ids.isEmpty()
            ? Map.<String, Task>of()
            : tasks
                  .findImported(courseId, ids)
                  .stream()
                  .collect(Collectors.toMap(Task::getExternalId, t -> t, (a, b) -> a));
        int created = 0,
            updated = 0,
            restored = 0;
        for (var w : work) {
            String id = (String) w.get("id");
            if (id == null) continue;
            String title = ClassroomMapper.title((String) w.get("title"));
            String description = ClassroomMapper.description((String) w.get("description"));
            var due = ClassroomMapper.dueDate(w, zone);
            String url = ClassroomMapper.url((String) w.get("alternateLink"));
            String state = String.valueOf(w.getOrDefault("state", "PUBLISHED"));
            String submission = submissions.getOrDefault(id, "NEW");
            var task = known.get(id);
            if (task == null) {
                tasks.save(
                    Task.imported(course.getSubjectId(), courseId, id, title, description, due, url, state, submission)
                );
                created++;
            } else {
                boolean wasUnavailable = !task.isSourceAvailable();
                boolean changed =
                    wasUnavailable ||
                    !Objects.equals(task.getTitle(), title) ||
                    !Objects.equals(task.getDescription(), description) ||
                    !Objects.equals(task.getDueDate(), due) ||
                    !Objects.equals(task.getExternalUrl(), url) ||
                    !Objects.equals(task.getExternalState(), state) ||
                    !Objects.equals(task.getSubmissionState(), submission);
                if (changed) {
                    task.updateFromSource(title, description, due, url, state, submission);
                    if (wasUnavailable) restored++;
                    else updated++;
                }
            }
        }
        int unavailable = 0;
        for (var t : tasks.findByCourses(List.of(courseId)))
            if (t.isSourceAvailable() && !ids.contains(t.getExternalId())) {
                t.markSourceUnavailable();
                unavailable++;
            }
        return new int[] { created, updated, restored, unavailable };
    }

    public void result(UUID revision, SyncResult r, boolean notify) {
        accounts.lockCurrent();
        var c = connections.findById(user());
        if (c.isEmpty() || !Objects.equals(c.get().getRevision(), revision)) return;
        var x = c.get();
        x.setLastAttempt(Instant.now());
        if (r.error() == null) {
            x.setLastSync(time.now());
            x.setLastResult(r.summary());
            x.setError(null);
        } else x.setError(r.error());
        connections.save(x);
        if (notify && (r.error() != null || r.changed())) events.publishEvent(
            new NoticeRequested(
                "classroom-sync:" + UUID.randomUUID(),
                "SYNC",
                r.error() == null ? "Синхронізація Google Classroom" : "Синхронізація Google Classroom не вдалася",
                r.summary()
            )
        );
    }
}
