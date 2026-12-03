package com.campus.hub.command;

/** A reversible timetable edit (Command pattern). */
public interface Command {
    void execute();

    void undo();

    String getDescription();
}
