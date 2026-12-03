package com.campus.hub.gui;

import com.campus.hub.model.User;
import com.campus.hub.service.AuthService;

/** Factory: picks the dashboard that matches the user's role. */
public final class DashboardFactory {

    private DashboardFactory() {
    }

    public static BaseDashboard create(User user, AuthService auth) {
        BaseDashboard d;
        switch (user.getRole()) {
            case ADMIN:
                d = new AdminDashboard(user, auth);
                break;
            case FACULTY:
                d = new FacultyDashboard(user, auth);
                break;
            default:
                d = new StudentDashboard(user, auth);
                break;
        }
        d.buildTabs();
        return d;
    }
}
