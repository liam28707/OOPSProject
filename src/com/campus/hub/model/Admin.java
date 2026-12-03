package com.campus.hub.model;

/** Administrator: manages data, generates timetables and decides bookings. */
public class Admin extends User {
    private static final long serialVersionUID = 1L;

    public Admin(String id, String name, String username, String password, String email) {
        super(id, name, username, password, email);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public String getDashboardTitle() {
        return "Admin Dashboard";
    }

    public boolean canApproveBookings() {
        return true;
    }
}
