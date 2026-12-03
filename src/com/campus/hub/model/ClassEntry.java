package com.campus.hub.model;

import java.io.Serializable;
import java.util.Objects;

/** One placed class: course + group in a room at a slot. Immutable; use withSlot/withRoom for copies. */
public final class ClassEntry implements Schedulable, Serializable {
    private static final long serialVersionUID = 1L;

    private final Course course;
    private final StudentGroup group;
    private final Room room;
    private final Faculty teacher;
    private final TimeSlot slot;

    public ClassEntry(Course course, StudentGroup group, Room room, Faculty teacher, TimeSlot slot) {
        this.course = course;
        this.group = group;
        this.room = room;
        this.teacher = teacher;
        this.slot = slot;
    }

    /** Teacher is taken from the course. */
    public ClassEntry(Course course, StudentGroup group, Room room, TimeSlot slot) {
        this(course, group, room, course.getTeacher(), slot);
    }

    public ClassEntry withSlot(TimeSlot newSlot) {
        return new ClassEntry(course, group, room, teacher, newSlot);
    }

    public ClassEntry withRoom(Room newRoom) {
        return new ClassEntry(course, group, newRoom, teacher, slot);
    }

    @Override
    public TimeSlot getSlot() {
        return slot;
    }

    @Override
    public Room getRoom() {
        return room;
    }

    @Override
    public Faculty getTeacher() {
        return teacher;
    }

    public Course getCourse() {
        return course;
    }

    public StudentGroup getGroup() {
        return group;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ClassEntry)) {
            return false;
        }
        ClassEntry e = (ClassEntry) o;
        return course.equals(e.course) && group.equals(e.group) && room.equals(e.room)
                && Objects.equals(teacher, e.teacher) && slot.equals(e.slot);
    }

    @Override
    public int hashCode() {
        return Objects.hash(course, group, room, teacher, slot);
    }

    @Override
    public String toString() {
        return course.getCode() + " (" + group.getName() + ") in " + room.getName() + " at " + slot;
    }
}
