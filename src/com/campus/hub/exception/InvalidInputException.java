package com.campus.hub.exception;

/** Thrown by {@code Validator} (and forms) on bad input data. */
public class InvalidInputException extends CampusException {
    private static final long serialVersionUID = 1L;
    private final String field;

    public InvalidInputException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
