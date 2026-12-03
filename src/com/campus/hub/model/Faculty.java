package com.campus.hub.model;

import java.util.HashSet;
import java.util.Set;

/** A teacher with a department and a weekly availability (all slots by default). */
public class Faculty extends User {
    private static final long serialVersionUID = 1L;

    private String department;
    private HashSet<TimeSlot> availability = new HashSet<>(TimeSlot.all());

    public Faculty(String id, String name, String username, String password, String email, String department) {
        super(id, name, username, password, email);
        this.department = department;
    }

    @Override
    public Role getRole() {
        return Role.FACULTY;
    }

    @Override
    public String getDashboardTitle() {
        return "Faculty Dashboard";
    }

    public boolean isAvailable(TimeSlot slot) {
        return availability.contains(slot);
    }

    public void setAvailability(Set<TimeSlot> slots) {
        availability = new HashSet<>(slots);
    }

    public Set<TimeSlot> getAvailability() {
        return Set.copyOf(availability);
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }
}
