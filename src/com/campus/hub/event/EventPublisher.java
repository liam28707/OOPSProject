package com.campus.hub.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Subject of the Observer pattern: forwards each event to every subscriber in subscription order. */
public class EventPublisher {
    private static final EventPublisher SHARED = new EventPublisher();

    private final List<CampusEventListener> listeners = new CopyOnWriteArrayList<>();

    /** The application-wide publisher (tests create their own instances). */
    public static EventPublisher getInstance() {
        return SHARED;
    }

    public void subscribe(CampusEventListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void unsubscribe(CampusEventListener listener) {
        listeners.remove(listener);
    }

    public void publish(CampusEvent event) {
        for (CampusEventListener l : listeners) {
            l.onEvent(event);
        }
    }
}
