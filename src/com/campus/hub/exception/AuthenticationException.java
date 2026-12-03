package com.campus.hub.exception;

/** Thrown on a bad username or password. */
public class AuthenticationException extends CampusException {
    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }
}
