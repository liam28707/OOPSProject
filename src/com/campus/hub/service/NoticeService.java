package com.campus.hub.service;

import com.campus.hub.event.CampusEvent;
import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.EventType;
import com.campus.hub.exception.DataStorageException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.exception.UnauthorizedActionException;
import com.campus.hub.model.Notice;
import com.campus.hub.model.Role;
import com.campus.hub.model.User;
import com.campus.hub.storage.DataStore;
import com.campus.hub.util.Validator;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

/** Notice board: admins and faculty post, everyone reads what is addressed to them. */
public class NoticeService {
    private final DataStore store;
    private final EventPublisher publisher;

    public NoticeService(DataStore store, EventPublisher publisher) {
        this.store = store;
        this.publisher = publisher;
    }

    /** Posts a notice for everyone. */
    public Notice post(User author, String title, String body)
            throws UnauthorizedActionException, InvalidInputException, DataStorageException {
        return post(author, title, body, null);
    }

    /** Posts a notice for one role ({@code audience == null} means everyone). */
    public Notice post(User author, String title, String body, Role audience)
            throws UnauthorizedActionException, InvalidInputException, DataStorageException {
        if (author.getRole() == Role.STUDENT) {
            throw new UnauthorizedActionException("Students cannot post notices");
        }
        Validator.requireNonBlank(title, "title");
        Validator.requireNonBlank(body, "body");
        int n = store.notices().findAll().size() + 1;
        while (store.notices().findById("N" + n) != null) {
            n++;
        }
        Notice notice = new Notice("N" + n, title.trim(), body.trim(), author, LocalDateTime.now(), audience);
        store.notices().save(notice);
        EnumSet<Role> roles = audience == null ? EnumSet.allOf(Role.class) : EnumSet.of(audience, Role.ADMIN);
        publisher.publish(CampusEvent.forRoles(EventType.NOTICE_POSTED, "New notice: " + notice.getTitle(), roles));
        AuditService.getInstance().log(author, "NOTICE_POSTED", notice.getId() + " " + notice.getTitle());
        return notice;
    }

    /** Notices visible to the user, newest first. */
    public List<Notice> getFor(User user) {
        return store.notices().findAll().stream().filter(n -> n.isVisibleTo(user))
                .sorted(Comparator.comparing(Notice::getPostedAt).reversed()).collect(Collectors.toList());
    }

    public void delete(String id, User user) throws UnauthorizedActionException, DataStorageException {
        Notice n = store.notices().findById(id);
        if (n == null) {
            return;
        }
        if (user.getRole() != Role.ADMIN && !user.equals(n.getAuthor())) {
            throw new UnauthorizedActionException("Only the author or an admin can delete this notice");
        }
        store.notices().delete(id);
        AuditService.getInstance().log(user, "NOTICE_DELETED", id);
    }
}
