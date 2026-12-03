package com.campus.hub.exception;

/** Root of every checked exception in Smart Campus Hub. */
public class CampusException extends Exception {
    private static final long serialVersionUID = 1L;
    private final String errorCode;

    public CampusException(String message) {
        this(message, null);
    }

    public CampusException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = getClass().getSimpleName();
    }

    public String getErrorCode() {
        return errorCode;
    }
}
