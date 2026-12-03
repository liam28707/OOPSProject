package com.campus.hub.command;

import java.util.ArrayDeque;
import java.util.Deque;

/** Runs commands and keeps the undo and redo stacks. A new command clears the redo stack. */
public class CommandManager {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void run(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public void undo() {
        if (canUndo()) {
            Command c = undoStack.pop();
            c.undo();
            redoStack.push(c);
        }
    }

    public void redo() {
        if (canRedo()) {
            Command c = redoStack.pop();
            c.execute();
            undoStack.push(c);
        }
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /** Description of the command Undo would revert, or null. */
    public String peekUndo() {
        return canUndo() ? undoStack.peek().getDescription() : null;
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
