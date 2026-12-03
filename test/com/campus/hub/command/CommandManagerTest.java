package com.campus.hub.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Course;
import com.campus.hub.model.CourseType;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomType;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.Timetable;
import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommandManagerTest {
    private Timetable tt;
    private ClassEntry a;
    private ClassEntry b;
    private Room other;
    private CommandManager manager;

    @BeforeEach
    void setUp() {
        Faculty f = new Faculty("F1", "T", "t", "x", "t@campus.edu", "CS");
        Course c = new Course("C1", "Course", 3, CourseType.LECTURE, 2, f);
        StudentGroup g = new StudentGroup("G1", "G1", 30);
        Room r = new Room("R1", "R1", 40, RoomType.LECTURE_HALL);
        other = new Room("R2", "R2", 40, RoomType.LECTURE_HALL);
        a = new ClassEntry(c, g, r, new TimeSlot(DayOfWeek.MONDAY, 1));
        b = new ClassEntry(c, g, r, new TimeSlot(DayOfWeek.TUESDAY, 2));
        tt = new Timetable();
        tt.add(a);
        tt.add(b);
        manager = new CommandManager();
    }

    private Set<ClassEntry> snapshot() {
        return new HashSet<>(tt.getEntries());
    }

    @Test
    void runUndoRedoRestoresExactTimetable() {
        Set<ClassEntry> original = snapshot();
        ClassEntry moved = a.withSlot(new TimeSlot(DayOfWeek.FRIDAY, 6)).withRoom(other);
        manager.run(new MoveClassCommand(tt, a, moved));
        Set<ClassEntry> afterMove = snapshot();
        assertEquals(Set.of(moved, b), afterMove);

        manager.undo();
        assertEquals(original, snapshot());
        manager.redo();
        assertEquals(afterMove, snapshot());

        manager.run(new RemoveClassCommand(tt, b));
        manager.run(new AddClassCommand(tt, b.withRoom(other)));
        manager.undo();
        manager.undo();
        manager.undo();
        assertEquals(original, snapshot());
        assertEquals(2, tt.size());
        assertFalse(manager.canUndo());
    }

    @Test
    void newCommandClearsRedo() {
        manager.run(new RemoveClassCommand(tt, a));
        manager.undo();
        assertTrue(manager.canRedo());
        manager.run(new RemoveClassCommand(tt, b));
        assertFalse(manager.canRedo());
        assertEquals(List.of(a), tt.getEntries());
    }
}
