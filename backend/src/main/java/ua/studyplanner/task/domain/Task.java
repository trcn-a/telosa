package ua.studyplanner.task.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.SecondaryRow;

@Entity
@Table(name = "tasks")
@SecondaryTable(name = Task.SNAPSHOTS, pkJoinColumns = @PrimaryKeyJoinColumn(name = "task_id"))
@SecondaryTable(name = Task.CLASSROOM, pkJoinColumns = @PrimaryKeyJoinColumn(name = "task_id"))
@SecondaryRow(table = Task.SNAPSHOTS, optional = true)
@SecondaryRow(table = Task.CLASSROOM, optional = true)
public class Task {

    static final String SNAPSHOTS = "task_prediction_snapshots";
    static final String CLASSROOM = "task_classroom_sources";

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID subjectId;

    private UUID parentTaskId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 5000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Priority priority;

    private LocalDate dueDate;
    private Integer estimatedMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanningTimeSource planningTimeSource = PlanningTimeSource.PREDICTION;

    @Enumerated(EnumType.STRING)
    @Column(length = 24)
    private TaskType taskType;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Difficulty difficulty;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant predictionDataAt;

    private UUID goalId;

    @Column(nullable = false, length = 5000)
    private String notes = "";

    @Transient
    private LocalDateTime scheduledStart;

    @Transient
    private LocalDateTime scheduledEnd;

    @Enumerated(EnumType.STRING)
    @Column(table = SNAPSHOTS, length = 24)
    private TaskType initialTaskType;

    @Enumerated(EnumType.STRING)
    @Column(table = SNAPSHOTS, length = 10)
    private Difficulty initialDifficulty;

    @Column(table = SNAPSHOTS)
    private Boolean predictionSnapshot;

    @Column(table = SNAPSHOTS)
    private Integer initialEstimatedMinutes;

    @Enumerated(EnumType.STRING)
    @Column(table = SNAPSHOTS, length = 10)
    private Priority initialPriority;

    @Column(table = SNAPSHOTS)
    private Instant characteristicsCapturedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TaskSource source = TaskSource.LOCAL;

    @Column(table = CLASSROOM)
    private UUID classroomCourseId;

    @Column(table = CLASSROOM, length = 100)
    private String externalId;

    @Column(table = CLASSROOM, length = 1000)
    private String externalUrl;

    @Column(table = CLASSROOM, length = 30)
    private String externalState;

    @Column(table = CLASSROOM, length = 30)
    private String submissionState;

    @Column(table = CLASSROOM)
    private Boolean sourceAvailable;

    @Column(table = CLASSROOM)
    private Instant externalSyncedAt;

    protected Task() {}

    public Task(
        UUID subjectId,
        UUID parentTaskId,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        LocalDate dueDate,
        Integer estimatedMinutes
    ) {
        this(subjectId, parentTaskId, title, description, status, priority, dueDate, estimatedMinutes, null, null);
    }

    public Task(
        UUID subjectId,
        UUID parentTaskId,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        LocalDate dueDate,
        Integer estimatedMinutes,
        TaskType taskType,
        Difficulty difficulty
    ) {
        this.id = UUID.randomUUID();
        this.subjectId = subjectId;
        this.parentTaskId = parentTaskId;
        this.title = title.strip();
        this.description = description.strip();
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.estimatedMinutes = estimatedMinutes;
        this.taskType = taskType;
        this.difficulty = difficulty;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
        snapshotCharacteristics(this.createdAt);
    }

    public static Task imported(
        UUID subjectId,
        UUID courseId,
        String externalId,
        String title,
        String description,
        LocalDate dueDate,
        String externalUrl,
        String externalState,
        String submissionState
    ) {
        Task t = new Task();
        t.id = UUID.randomUUID();
        t.createdAt = Instant.now();
        t.updatedAt = t.createdAt;
        t.predictionDataAt = t.createdAt;
        t.subjectId = subjectId;
        t.title = title.strip();
        t.description = description == null ? "" : description.strip();
        t.status = TaskStatus.TODO;
        t.priority = Priority.MEDIUM;
        t.dueDate = dueDate;
        t.source = TaskSource.CLASSROOM;
        t.classroomCourseId = courseId;
        t.externalId = externalId;
        t.externalUrl = externalUrl;
        t.externalState = externalState;
        t.submissionState = submissionState;
        t.sourceAvailable = true;
        t.externalSyncedAt = t.createdAt;
        return t;
    }

    public void update(
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        LocalDate dueDate,
        Integer estimatedMinutes
    ) {
        this.title = title.strip();
        this.description = description.strip();
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.estimatedMinutes = estimatedMinutes;
        this.updatedAt = Instant.now();
        predictionDataChanged();
    }

    public void changeDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
        this.updatedAt = Instant.now();
        predictionDataChanged();
    }

    public void changeStatus(TaskStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
        predictionDataChanged();
    }

    public void setCharacteristics(TaskType taskType, Difficulty difficulty) {
        this.taskType = taskType;
        this.difficulty = difficulty;
    }

    public void setPlanningTimeSource(PlanningTimeSource source) {
        planningTimeSource = source == null ? PlanningTimeSource.PREDICTION : source;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes.strip();
    }

    public void assignGoal(UUID goalId) {
        this.goalId = goalId;
        this.updatedAt = Instant.now();
    }

    public void schedule(LocalDateTime start, LocalDateTime end) {
        scheduledStart = start;
        scheduledEnd = end;
    }

    public void predictionDataChanged() {
        predictionDataAt = Instant.now();
    }

    public boolean captureCharacteristics() {
        if (characteristicsCapturedAt != null) return false;
        snapshotCharacteristics(Instant.now());
        return true;
    }

    private void snapshotCharacteristics(Instant at) {
        initialTaskType = taskType;
        initialDifficulty = difficulty;
        initialPriority = priority;
        initialEstimatedMinutes = estimatedMinutes;
        predictionSnapshot = true;
        characteristicsCapturedAt = at;
        predictionDataAt = at;
    }

    public void updateFromSource(
        String title,
        String description,
        LocalDate dueDate,
        String externalUrl,
        String externalState,
        String submissionState
    ) {
        this.title = title.strip();
        this.description = description == null ? "" : description.strip();
        this.dueDate = dueDate;
        this.externalUrl = externalUrl;
        this.externalState = externalState;
        this.submissionState = submissionState;
        this.sourceAvailable = true;
        this.externalSyncedAt = Instant.now();
        this.updatedAt = this.externalSyncedAt;
    }

    public void markSourceUnavailable() {
        if (!isImported() || !isSourceAvailable()) return;
        sourceAvailable = false;
        externalSyncedAt = Instant.now();
        updatedAt = externalSyncedAt;
    }

    public boolean hasPredictionSnapshot() {
        return Boolean.TRUE.equals(predictionSnapshot);
    }

    public boolean isImported() {
        return source == TaskSource.CLASSROOM;
    }

    public boolean isSourceAvailable() {
        return sourceAvailable == null || sourceAvailable;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public UUID getParentTaskId() {
        return parentTaskId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Integer getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public PlanningTimeSource getPlanningTimeSource() {
        return planningTimeSource;
    }

    public TaskType getTaskType() {
        return taskType;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getPredictionDataAt() {
        return predictionDataAt;
    }

    public UUID getGoalId() {
        return goalId;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    public LocalDateTime getScheduledEnd() {
        return scheduledEnd;
    }

    public TaskType getInitialTaskType() {
        return initialTaskType;
    }

    public Difficulty getInitialDifficulty() {
        return initialDifficulty;
    }

    public Integer getInitialEstimatedMinutes() {
        return initialEstimatedMinutes;
    }

    public Priority getInitialPriority() {
        return initialPriority;
    }

    public Instant getCharacteristicsCapturedAt() {
        return characteristicsCapturedAt;
    }

    public TaskSource getSource() {
        return source;
    }

    public UUID getClassroomCourseId() {
        return classroomCourseId;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getExternalUrl() {
        return externalUrl;
    }

    public String getExternalState() {
        return externalState;
    }

    public String getSubmissionState() {
        return submissionState;
    }
}
