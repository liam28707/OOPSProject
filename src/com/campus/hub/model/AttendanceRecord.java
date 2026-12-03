package com.campus.hub.model;

import java.io.Serializable;
import java.time.LocalDate;

/** Whether one student was present for one course on one date. */
public class AttendanceRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Student student;
    private final Course course;
    private final LocalDate date;
    private final boolean present;

    public AttendanceRecord(Student student, Course course, LocalDate date, boolean present) {
        this.student = student;
        this.course = course;
        this.date = date;
        this.present = present;
    }

    /** Unique key: re-marking the same student, course and date replaces the record. */
    public String key() {
        return student.getId() + "|" + course.getCode() + "|" + date;
    }

    public boolean isPresent() {
        return present;
    }

    public Student getStudent() {
        return student;
    }

    public Course getCourse() {
        return course;
    }

    public LocalDate getDate() {
        return date;
    }
}
