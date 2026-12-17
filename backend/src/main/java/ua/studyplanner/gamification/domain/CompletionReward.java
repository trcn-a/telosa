package ua.studyplanner.gamification.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name = "completion_rewards")
public class CompletionReward {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "task_id")
    private UUID taskId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "points")
    private int points;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "kind")
    private String kind;

    @Column(name = "basis")
    private String basis;

    @Column(name = "goal_id")
    private UUID goalId;

    @Column(name = "parent_task_id")
    private UUID parentTaskId;

    public CompletionReward() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID value) {
        id = value;
    }

    public UUID getTaskId() {
        return taskId;
    }

    public void setTaskId(UUID value) {
        taskId = value;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID value) {
        userId = value;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int value) {
        points = value;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant value) {
        completedAt = value;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String value) {
        kind = value;
    }

    public String getBasis() {
        return basis;
    }

    public void setBasis(String value) {
        basis = value;
    }

    public UUID getGoalId() {
        return goalId;
    }

    public void setGoalId(UUID value) {
        goalId = value;
    }

    public UUID getParentTaskId() {
        return parentTaskId;
    }

    public void setParentTaskId(UUID value) {
        parentTaskId = value;
    }
}
