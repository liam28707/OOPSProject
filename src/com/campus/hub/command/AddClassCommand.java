package com.campus.hub.command;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** Adds one class to the timetable. */
public class AddClassCommand implements Command {
    private final Timetable timetable;
    private final ClassEntry entry;

    public AddClassCommand(Timetable timetable, ClassEntry entry) {
        this.timetable = timetable;
        this.entry = entry;
    }

    @Override
    public void execute() {
        timetable.add(entry);
    }

    @Override
    public void undo() {
        timetable.remove(entry);
    }

    @Override
    public String getDescription() {
        return "Add " + entry;
    }
}
