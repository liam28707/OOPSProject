package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** A room hosts at most one class per slot. */
public class RoomClashConstraint extends AbstractConstraint {

    public RoomClashConstraint() {
        super("Room clash");
    }

    @Override
    public boolean isSatisfied(ClassEntry candidate, Timetable timetable) {
        return timetable.findByRoom(candidate.getRoom()).stream()
                .noneMatch(e -> e.getSlot().equals(candidate.getSlot()));
    }

    @Override
    public String getViolationMessage(ClassEntry c) {
        return name + ": room " + c.getRoom().getName() + " is already in use at " + c.getSlot();
    }
}
