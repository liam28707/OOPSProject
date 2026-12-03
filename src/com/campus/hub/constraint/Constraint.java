package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/**
 * A hard scheduling rule (Strategy pattern).
 * {@code timetable} is everything already placed, not including {@code candidate}.
 */
public interface Constraint {
    String getName();

    boolean isSatisfied(ClassEntry candidate, Timetable timetable);

    String getViolationMessage(ClassEntry candidate);
}
