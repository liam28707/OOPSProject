package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** The slot must be in the teacher's declared availability. */
public class TeacherAvailabilityConstraint extends AbstractConstraint {

    public TeacherAvailabilityConstraint() {
        super("Teacher availability");
    }

    @Override
    public boolean isSatisfied(ClassEntry candidate, Timetable timetable) {
        return candidate.getTeacher().isAvailable(candidate.getSlot());
    }

    @Override
    public String getViolationMessage(ClassEntry c) {
        return name + ": " + c.getTeacher().getName() + " is not available at " + c.getSlot();
    }
}
