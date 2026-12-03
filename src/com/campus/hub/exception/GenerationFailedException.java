package com.campus.hub.exception;

/** Thrown when no feasible timetable (or exam schedule) can be found. */
public class GenerationFailedException extends CampusException {
    private static final long serialVersionUID = 1L;
    private final String hardestSession;

    public GenerationFailedException(String message, String hardestSession) {
        super(message);
        this.hardestSession = hardestSession;
    }

    public String getHardestSession() {
        return hardestSession;
    }
}
