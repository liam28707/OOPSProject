package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** Holds the rule name and a default violation message. */
public abstract class AbstractConstraint implements Constraint {
    protected final String name;

    protected AbstractConstraint(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public abstract boolean isSatisfied(ClassEntry candidate, Timetable timetable);

    @Override
    public String getViolationMessage(ClassEntry candidate) {
        return name + " violated by " + candidate;
    }
}
