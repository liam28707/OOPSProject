package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** A teacher is in at most one class per slot. */
public class TeacherClashConstraint extends AbstractConstraint {

    public TeacherClashConstraint() {
        super("Teacher clash");
    }

    @Override
    public boolean isSatisfied(ClassEntry candidate, Timetable timetable) {
        return timetable.findByTeacher(candidate.getTeacher()).stream()
                .noneMatch(e -> e.getSlot().equals(candidate.getSlot()));
    }

    @Override
    public String getViolationMessage(ClassEntry c) {
        return name + ": " + c.getTeacher().getName() + " already teaches at " + c.getSlot();
    }
}
