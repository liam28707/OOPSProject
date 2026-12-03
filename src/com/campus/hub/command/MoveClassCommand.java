package com.campus.hub.command;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** Replaces a class with a copy in another slot and/or room. */
public class MoveClassCommand implements Command {
    private final Timetable timetable;
    private final ClassEntry before;
    private final ClassEntry after;

    public MoveClassCommand(Timetable timetable, ClassEntry before, ClassEntry after) {
        this.timetable = timetable;
        this.before = before;
        this.after = after;
    }

    @Override
    public void execute() {
        timetable.remove(before);
        timetable.add(after);
    }

    @Override
    public void undo() {
        timetable.remove(after);
        timetable.add(before);
    }

    @Override
    public String getDescription() {
        return "Move " + before + " to " + after.getRoom().getName() + " at " + after.getSlot();
    }
}
