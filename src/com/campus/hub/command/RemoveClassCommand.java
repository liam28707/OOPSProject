package com.campus.hub.command;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;

/** Removes one class from the timetable. */
public class RemoveClassCommand implements Command {
    private final Timetable timetable;
    private final ClassEntry entry;

    public RemoveClassCommand(Timetable timetable, ClassEntry entry) {
        this.timetable = timetable;
        this.entry = entry;
    }

    @Override
    public void execute() {
        timetable.remove(entry);
    }

    @Override
    public void undo() {
        timetable.add(entry);
    }

    @Override
    public String getDescription() {
        return "Remove " + entry;
    }
}
