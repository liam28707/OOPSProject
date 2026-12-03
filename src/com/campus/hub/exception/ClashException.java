package com.campus.hub.exception;

import java.util.ArrayList;
import java.util.List;

/** Thrown when a change would break one or more scheduling rules. */
public class ClashException extends CampusException {
    private static final long serialVersionUID = 1L;
    private final ArrayList<String> violations;

    public ClashException(String message, List<String> violations) {
        super(message);
        this.violations = new ArrayList<>(violations);
    }

    public List<String> getViolations() {
        return List.copyOf(violations);
    }
}
