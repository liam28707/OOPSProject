package com.campus.hub.engine;

import com.campus.hub.model.Course;
import com.campus.hub.model.StudentGroup;

/** One weekly session of a course for a group that the generator must place. */
public class SessionRequest {
    private final Course course;
    private final StudentGroup group;
    private final int sessionNo;
    /** Number of (room, slot) pairs that pass the static checks; set by the generator for MRV ordering. */
    public int candidateCount;

    public SessionRequest(Course course, StudentGroup group, int sessionNo) {
        this.course = course;
        this.group = group;
        this.sessionNo = sessionNo;
    }

    public Course getCourse() {
        return course;
    }

    public StudentGroup getGroup() {
        return group;
    }

    public int getSessionNo() {
        return sessionNo;
    }

    @Override
    public String toString() {
        return course.getCode() + " for " + group.getName() + " (session " + sessionNo + ")";
    }
}
