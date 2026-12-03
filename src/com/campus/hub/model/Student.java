package com.campus.hub.model;

/** A student; belongs to exactly one {@link StudentGroup}. */
public class Student extends User {
    private static final long serialVersionUID = 1L;

    private String rollNo;
    private StudentGroup group;

    public Student(String id, String name, String username, String password, String email,
                   String rollNo, StudentGroup group) {
        super(id, name, username, password, email);
        this.rollNo = rollNo;
        this.group = group;
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    @Override
    public String getDashboardTitle() {
        return "Student Dashboard";
    }

    public StudentGroup getGroup() {
        return group;
    }

    public void setGroup(StudentGroup group) {
        this.group = group;
    }

    public String getRollNo() {
        return rollNo;
    }

    public void setRollNo(String rollNo) {
        this.rollNo = rollNo;
    }
}
