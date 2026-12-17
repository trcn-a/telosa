package ua.studyplanner.goal.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "learning_goals")
public class LearningGoal {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID subjectId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 5000)
    private String description;

    private LocalDate dueDate;
    private Instant archivedAt;
    private Instant createdAt;
    private Instant updatedAt;

    protected LearningGoal() {}

    public LearningGoal(UUID subjectId, String title, String description, LocalDate dueDate) {
        this.id = UUID.randomUUID();
        this.subjectId = subjectId;
        this.title = title.strip();
        this.description = description == null ? "" : description.strip();
        this.dueDate = dueDate;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void update(String title, String description, LocalDate dueDate) {
        this.title = title.strip();
        this.description = description == null ? "" : description.strip();
        this.dueDate = dueDate;
        this.updatedAt = Instant.now();
    }

    public void changeDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
        this.updatedAt = Instant.now();
    }

    public void archive() {
        if (archivedAt == null) {
            archivedAt = Instant.now();
            updatedAt = archivedAt;
        }
    }

    public void reopen() {
        if (archivedAt != null) {
            archivedAt = null;
            updatedAt = Instant.now();
        }
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Instant getArchivedAt() {
        return archivedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
