package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** A student group is in at most one class per slot. */
public class GroupClashConstraint extends AbstractConstraint {

    public GroupClashConstraint() {
        super("Group clash");
    }

    @Override
    public boolean isSatisfied(ClassEntry candidate, Timetable timetable) {
        return timetable.findByGroup(candidate.getGroup()).stream()
                .noneMatch(e -> e.getSlot().equals(candidate.getSlot()));
    }

    @Override
    public String getViolationMessage(ClassEntry c) {
        return name + ": group " + c.getGroup().getName() + " already has a class at " + c.getSlot();
    }
}
