package com.campus.hub.model;

import java.io.Serializable;
import java.time.LocalDate;

/** One exam sitting of a course for one student group. */
public class Exam implements Schedulable, Serializable {
    private static final long serialVersionUID = 1L;

    private final Course course;
    private final StudentGroup group;
    private final Room room;
    private final TimeSlot slot;
    private final Faculty invigilator;
    private final LocalDate date;

    public Exam(Course course, StudentGroup group, Room room, TimeSlot slot, Faculty invigilator, LocalDate date) {
        this.course = course;
        this.group = group;
        this.room = room;
        this.slot = slot;
        this.invigilator = invigilator;
        this.date = date;
    }

    @Override
    public TimeSlot getSlot() {
        return slot;
    }

    @Override
    public Room getRoom() {
        return room;
    }

    /** The invigilator is the responsible teacher of an exam. */
    @Override
    public Faculty getTeacher() {
        return invigilator;
    }

    public Course getCourse() {
        return course;
    }

    public StudentGroup getGroup() {
        return group;
    }

    public LocalDate getDate() {
        return date;
    }
}
