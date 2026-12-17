package ua.studyplanner.subject.service;

import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.security.CurrentUser;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.common.exception.ResourceNotFoundException;
import ua.studyplanner.subject.domain.Subject;
import ua.studyplanner.subject.dto.SubjectDeleting;
import ua.studyplanner.subject.dto.SubjectInput;
import ua.studyplanner.subject.dto.SubjectView;
import ua.studyplanner.subject.repository.SubjectRepository;

@Service
@Transactional
public class SubjectService {

    private final SubjectRepository subjects;
    private final AccountAccess accounts;
    private final ApplicationEventPublisher events;

    public SubjectService(SubjectRepository subjects, AccountAccess accounts, ApplicationEventPublisher events) {
        this.subjects = subjects;
        this.accounts = accounts;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<SubjectView> subjects() {
        return subjects.findByUserIdOrderByCreatedAtAsc(CurrentUser.id()).stream().map(SubjectView::of).toList();
    }

    public SubjectView createSubject(SubjectInput input) {
        Subject subject = new Subject(input.name(), input.description(), input.color());
        subject.assignUser(CurrentUser.id());
        return SubjectView.of(subjects.save(subject));
    }

    public SubjectView updateSubject(UUID id, SubjectInput input) {
        accounts.lockCurrent();
        Subject subject = subjects.findLockedByIdAndUserId(id, CurrentUser.id()).orElseThrow(SubjectService::notFound);
        subject.update(input.name(), input.description(), input.color());
        return SubjectView.of(subject);
    }

    public void deleteSubject(UUID id) {
        accounts.lockCurrent();
        Subject subject = subjects.findLockedByIdAndUserId(id, CurrentUser.id()).orElseThrow(SubjectService::notFound);
        events.publishEvent(new SubjectDeleting(subject.getId()));
        subjects.delete(subject);
        subjects.flush();
    }

    @Transactional(readOnly = true)
    public void requireExists(UUID id) {
        if (!subjects.existsByIdAndUserId(id, CurrentUser.id())) {
            throw notFound();
        }
    }

    public void lockForTaskChange(UUID id) {
        accounts.lockCurrent();
        subjects.findLockedByIdAndUserId(id, CurrentUser.id()).orElseThrow(SubjectService::notFound);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Предмет не знайдено");
    }
}
