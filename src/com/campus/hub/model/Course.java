package com.campus.hub.model;

import java.io.Serializable;
import java.util.Objects;

/** A course with one teacher and 1-3 weekly sessions. Identified by its code. */
public class Course implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String code;
    private String title;
    private int creditHours;
    private CourseType type;
    private int sessionsPerWeek;
    private Faculty teacher;

    public Course(String code, String title, int creditHours, CourseType type, int sessionsPerWeek, Faculty teacher) {
        this.code = code;
        this.title = title;
        this.creditHours = creditHours;
        this.type = type;
        this.sessionsPerWeek = sessionsPerWeek;
        this.teacher = teacher;
    }

    /** Labs need a LAB room; lectures need a lecture hall (seminar rooms are also accepted). */
    public RoomType getRequiredRoomType() {
        return type == CourseType.LAB ? RoomType.LAB : RoomType.LECTURE_HALL;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getCreditHours() {
        return creditHours;
    }

    public void setCreditHours(int creditHours) {
        this.creditHours = creditHours;
    }

    public CourseType getType() {
        return type;
    }

    public void setType(CourseType type) {
        this.type = type;
    }

    public int getSessionsPerWeek() {
        return sessionsPerWeek;
    }

    public void setSessionsPerWeek(int sessionsPerWeek) {
        this.sessionsPerWeek = sessionsPerWeek;
    }

    public Faculty getTeacher() {
        return teacher;
    }

    public void setTeacher(Faculty teacher) {
        this.teacher = teacher;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Course && ((Course) o).code.equals(code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }

    @Override
    public String toString() {
        return code + " - " + title;
    }
}
