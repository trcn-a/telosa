package ua.studyplanner.session.service;

import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.session.domain.*;
import ua.studyplanner.session.dto.SessionRecord;
import ua.studyplanner.session.repository.StudySessionRepository;

@Service
@Transactional
public class SessionPlanningService {

    private final StudySessionRepository sessions;
    private final AccountAccess accounts;

    public SessionPlanningService(StudySessionRepository sessions, AccountAccess accounts) {
        this.sessions = sessions;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public List<SessionRecord> planned() {
        return sessions
            .findByUserIdAndStatusOrderByStartedAtAsc(CurrentUser.id(), SessionStatus.PLANNED)
            .stream()
            .filter(s -> s.getSource() == SessionSource.AUTO)
            .map(SessionRecord::of)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<SessionRecord> recorded() {
        return sessions
            .findByUserIdAndStatusInOrderByStartedAtAsc(
                CurrentUser.id(),
                List.of(SessionStatus.RUNNING, SessionStatus.COMPLETED)
            )
            .stream()
            .map(SessionRecord::of)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<SessionRecord> history() {
        return sessions.findByUserIdOrderByStartedAtAsc(CurrentUser.id()).stream().map(SessionRecord::of).toList();
    }

    public void retirePlanned(UUID id, Instant now) {
        accounts.lockCurrent();
        sessions
            .findOwned(id, CurrentUser.id())
            .filter(s -> s.getStatus() == SessionStatus.PLANNED && s.getSource() == SessionSource.AUTO)
            .ifPresent(s -> {
                if (s.getEndedAt().isAfter(now)) sessions.delete(s);
                else s.skip();
            });
        sessions.flush();
    }

    public void addPlanned(List<SessionRecord> values) {
        accounts.lockCurrent();
        for (var v : values) {
            if (!sessions.ownsTask(v.taskId(), CurrentUser.id())) throw new ResourceNotFoundException(
                "Завдання не знайдено"
            );
            sessions.save(StudySession.planned(v.id(), v.taskId(), v.startedAt(), v.endedAt(), SessionSource.AUTO));
        }
        sessions.flush();
    }

    public SessionRecord requirePlanned(UUID id, boolean manualTask) {
        var found = manualTask
            ? sessions
                  .planned(id, CurrentUser.id())
                  .stream()
                  .filter(s -> s.getSource() == SessionSource.MANUAL)
                  .findFirst()
            : ownedPlanned(id);
        return found.map(SessionRecord::of).orElseThrow(SessionPlanningService::plannedNotFound);
    }

    public void move(UUID id, Instant start, Instant end) {
        accounts.lockCurrent();
        var session = ownedPlanned(id).orElseThrow(SessionPlanningService::plannedNotFound);
        session.reschedule(start, end);
        session.pin();
        sessions.flush();
    }

    private Optional<StudySession> ownedPlanned(UUID id) {
        return sessions.findOwned(id, CurrentUser.id()).filter(s -> s.getStatus() == SessionStatus.PLANNED);
    }

    private static ResourceNotFoundException plannedNotFound() {
        return new ResourceNotFoundException("Заплановане заняття не знайдено");
    }
}
