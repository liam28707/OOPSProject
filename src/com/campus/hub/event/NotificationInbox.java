package com.campus.hub.event;

import com.campus.hub.model.User;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Collects the events addressed to one user. One inbox per user lives for the whole run,
 * so notifications sent while someone else is logged in are waiting at the next login.
 */
public class NotificationInbox implements CampusEventListener {
    private static final Map<String, NotificationInbox> INBOXES = new HashMap<>();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final User owner;
    private final List<String> messages = new ArrayList<>();
    private int unread;

    public NotificationInbox(User owner) {
        this.owner = owner;
    }

    /** The user's inbox, created and subscribed to {@code publisher} on first use. */
    public static synchronized NotificationInbox forUser(User user, EventPublisher publisher) {
        return INBOXES.computeIfAbsent(user.getUsername(), k -> {
            NotificationInbox inbox = new NotificationInbox(user);
            publisher.subscribe(inbox);
            return inbox;
        });
    }

    @Override
    public synchronized void onEvent(CampusEvent event) {
        if (event.isFor(owner)) {
            messages.add(0, "[" + event.getTime().format(TIME) + "] " + event.getMessage());
            unread++;
        }
    }

    public synchronized int unreadCount() {
        return unread;
    }

    public synchronized void markAllRead() {
        unread = 0;
    }

    public synchronized List<String> getMessages() {
        return List.copyOf(messages);
    }
}
