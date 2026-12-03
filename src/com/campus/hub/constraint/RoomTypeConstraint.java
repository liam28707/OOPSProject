package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.RoomType;
import com.campus.hub.model.Timetable;

/** Lab courses only in LAB rooms; lectures only in lecture halls or seminar rooms. */
public class RoomTypeConstraint extends AbstractConstraint {

    public RoomTypeConstraint() {
        super("Room type");
    }

    @Override
    public boolean isSatisfied(ClassEntry candidate, Timetable timetable) {
        RoomType needed = candidate.getCourse().getRequiredRoomType();
        RoomType actual = candidate.getRoom().getType();
        return needed == RoomType.LAB ? actual == RoomType.LAB : actual != RoomType.LAB;
    }

    @Override
    public String getViolationMessage(ClassEntry c) {
        return name + ": " + c.getCourse().getCode() + " is a " + c.getCourse().getType()
                + " course but " + c.getRoom().getName() + " is a " + c.getRoom().getType();
    }
}
