package com.campus.hub.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A cohort of students (for example CS-2A) that attends classes together. */
public class StudentGroup implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private int size;
    private ArrayList<Course> courses = new ArrayList<>();

    public StudentGroup(String id, String name, int size) {
        this.id = id;
        this.name = name;
        this.size = size;
    }

    public void addCourse(Course course) {
        if (!courses.contains(course)) {
            courses.add(course);
        }
    }

    public List<Course> getCourses() {
        return List.copyOf(courses);
    }

    public void setCourses(List<Course> list) {
        courses = new ArrayList<>(list);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof StudentGroup && ((StudentGroup) o).id.equals(id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name;
    }
}
