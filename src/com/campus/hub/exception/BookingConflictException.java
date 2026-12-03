package com.campus.hub.exception;

import java.util.List;

/** Thrown when a room or slot is already taken. */
public class BookingConflictException extends ClashException {
    private static final long serialVersionUID = 1L;

    public BookingConflictException(String message, List<String> violations) {
        super(message, violations);
    }
}
