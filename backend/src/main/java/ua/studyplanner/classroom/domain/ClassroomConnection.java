package ua.studyplanner.classroom.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "classroom_connection")
public class ClassroomConnection {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "refresh_token")
    private String refreshToken;

    @Column(name = "revision")
    private UUID revision;

    @Column(name = "auto_sync")
    private boolean autoSync = true;

    @Column(name = "last_attempt")
    private Instant lastAttempt;

    @Column(name = "last_sync")
    private Instant lastSync;

    @Column(name = "last_result")
    private String lastResult;

    @Column(name = "error")
    private String error;

    public ClassroomConnection() {}

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID value) {
        userId = value;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String value) {
        refreshToken = value;
    }

    public UUID getRevision() {
        return revision;
    }

    public void setRevision(UUID value) {
        revision = value;
    }

    public boolean isAutoSync() {
        return autoSync;
    }

    public Instant getLastAttempt() {
        return lastAttempt;
    }

    public void setLastAttempt(Instant value) {
        lastAttempt = value;
    }

    public Instant getLastSync() {
        return lastSync;
    }

    public void setLastSync(Instant value) {
        lastSync = value;
    }

    public String getLastResult() {
        return lastResult;
    }

    public void setLastResult(String value) {
        lastResult = value;
    }

    public String getError() {
        return error;
    }

    public void setError(String value) {
        error = value;
    }
}
