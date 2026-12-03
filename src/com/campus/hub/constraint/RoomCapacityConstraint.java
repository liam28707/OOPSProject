package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** The room must seat the whole group. */
public class RoomCapacityConstraint extends AbstractConstraint {

    public RoomCapacityConstraint() {
        super("Room capacity");
    }

    @Override
    public boolean isSatisfied(ClassEntry candidate, Timetable timetable) {
        return candidate.getRoom().fits(candidate.getGroup().getSize());
    }

    @Override
    public String getViolationMessage(ClassEntry c) {
        return name + ": room " + c.getRoom().getName() + " seats " + c.getRoom().getCapacity()
                + " but group " + c.getGroup().getName() + " has " + c.getGroup().getSize() + " students";
    }
}
