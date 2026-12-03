package com.campus.hub.constraint;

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
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** One passing and one failing case for each of the 7 constraints. */
class ConstraintTest {
    private Faculty t1;
    private Faculty t2;
    private Course lecture;
    private Course lecture2;
    private Course lab;
    private StudentGroup g1;
    private StudentGroup g2;
    private Room hall;
    private Room hall2;
    private Room labRoom;
    private Timetable tt;

    private static TimeSlot mon(int p) {
        return new TimeSlot(DayOfWeek.MONDAY, p);
    }

    @BeforeEach
    void setUp() {
        t1 = new Faculty("F1", "Teacher One", "t1", "x", "t1@campus.edu", "CS");
        t2 = new Faculty("F2", "Teacher Two", "t2", "x", "t2@campus.edu", "CS");
        lecture = new Course("C1", "Lecture", 3, CourseType.LECTURE, 3, t1);
        lecture2 = new Course("C2", "Other", 3, CourseType.LECTURE, 3, t2);
        lab = new Course("C3", "Lab", 1, CourseType.LAB, 2, t2);
        g1 = new StudentGroup("G1", "G1", 40);
        g2 = new StudentGroup("G2", "G2", 40);
        hall = new Room("R1", "Hall 1", 50, RoomType.LECTURE_HALL);
        hall2 = new Room("R2", "Hall 2", 30, RoomType.LECTURE_HALL);
        labRoom = new Room("R3", "Lab 1", 50, RoomType.LAB);
        tt = new Timetable();
        tt.add(new ClassEntry(lecture, g1, hall, mon(1)));
    }

    @Test
    void teacherClash() {
        Constraint c = new TeacherClashConstraint();
        assertFalse(c.isSatisfied(new ClassEntry(lecture, g2, labRoom, mon(1)), tt));
        assertTrue(c.isSatisfied(new ClassEntry(lecture, g2, labRoom, mon(2)), tt));
    }

    @Test
    void groupClash() {
        Constraint c = new GroupClashConstraint();
        assertFalse(c.isSatisfied(new ClassEntry(lecture2, g1, hall2, mon(1)), tt));
        assertTrue(c.isSatisfied(new ClassEntry(lecture2, g2, hall2, mon(1)), tt));
    }

    @Test
    void roomClash() {
        Constraint c = new RoomClashConstraint();
        assertFalse(c.isSatisfied(new ClassEntry(lecture2, g2, hall, mon(1)), tt));
        assertTrue(c.isSatisfied(new ClassEntry(lecture2, g2, hall2, mon(1)), tt));
    }

    @Test
    void roomCapacity() {
        Constraint c = new RoomCapacityConstraint();
        assertFalse(c.isSatisfied(new ClassEntry(lecture2, g2, hall2, mon(2)), tt));
        assertTrue(c.isSatisfied(new ClassEntry(lecture2, g2, hall, mon(2)), tt));
    }

    @Test
    void roomType() {
        Constraint c = new RoomTypeConstraint();
        assertFalse(c.isSatisfied(new ClassEntry(lab, g2, hall, mon(2)), tt));
        assertFalse(c.isSatisfied(new ClassEntry(lecture2, g2, labRoom, mon(2)), tt));
        assertTrue(c.isSatisfied(new ClassEntry(lab, g2, labRoom, mon(2)), tt));
    }

    @Test
    void teacherAvailability() {
        t2.setAvailability(Set.of(mon(3)));
        Constraint c = new TeacherAvailabilityConstraint();
        assertFalse(c.isSatisfied(new ClassEntry(lecture2, g2, hall, mon(2)), tt));
        assertTrue(c.isSatisfied(new ClassEntry(lecture2, g2, hall, mon(3)), tt));
    }

    @Test
    void maxConsecutive() {
        tt.add(new ClassEntry(lecture, g1, hall, mon(2)));
        tt.add(new ClassEntry(lecture, g1, hall, mon(3)));
        Constraint c = new MaxConsecutiveConstraint(3);
        assertFalse(c.isSatisfied(new ClassEntry(lecture, g1, hall, mon(4)), tt));
        assertTrue(c.isSatisfied(new ClassEntry(lecture, g1, hall, mon(5)), tt));
    }

    @Test
    void defaultSetHasSevenRulesAndListsViolations() {
        ConstraintSet set = ConstraintSet.defaultSet();
        assertEquals(7, set.getConstraints().size());
        ClassEntry bad = new ClassEntry(lab, g1, hall2, mon(1)); // wrong type, too small, group clash
        assertEquals(3, set.violations(bad, tt).size());
        assertTrue(set.isFeasible(new ClassEntry(lecture2, g2, hall, mon(2)), tt));
    }
}
