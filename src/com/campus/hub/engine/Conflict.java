package com.campus.hub.engine;

import com.campus.hub.model.ClassEntry;

/** One rule broken by one timetable entry. */
public class Conflict {
    private final ClassEntry entry;
    private final String constraintName;
    private final String message;

    public Conflict(ClassEntry entry, String constraintName, String message) {
        this.entry = entry;
        this.constraintName = constraintName;
        this.message = message;
    }

    public ClassEntry getEntry() {
        return entry;
    }

    public String getConstraintName() {
        return constraintName;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return entry + ": " + message;
    }
}
