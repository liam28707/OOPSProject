package com.campus.hub.exception;

/** Thrown on a file read or write failure. */
public class DataStorageException extends CampusException {
    private static final long serialVersionUID = 1L;

    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
