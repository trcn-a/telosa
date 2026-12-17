package ua.studyplanner.notification.service;

import java.util.*;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.studyplanner.account.service.AccountAccess;
import ua.studyplanner.notification.dto.*;

@Service
public class NotificationService {

    private final NotificationDataService repository;
    private final AccountAccess accounts;

    public NotificationService(NotificationDataService repository, AccountAccess accounts) {
        this.repository = repository;
        this.accounts = accounts;
    }

    @EventListener
    @Transactional
    public void receive(NoticeRequested notice) {
        accounts.lockCurrent();
        repository.add(notice);
    }

    @Transactional(readOnly = true)
    public List<NoticeView> list() {
        return repository.list();
    }

    @Transactional
    public void read(UUID id) {
        repository.read(id);
    }

    @Transactional
    public void readAll() {
        repository.readAll();
    }
}
