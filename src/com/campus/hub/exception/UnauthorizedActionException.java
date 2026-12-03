package com.campus.hub.exception;

/** Thrown when the user's role lacks permission for an action. */
public class UnauthorizedActionException extends CampusException {
    private static final long serialVersionUID = 1L;

    public UnauthorizedActionException(String message) {
        super(message);
    }
}
