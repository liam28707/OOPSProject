package com.campus.hub.gui;

import com.campus.hub.model.User;
import com.campus.hub.service.AuthService;

/** Faculty tabs: Timetable, Bookings, Attendance, Notices. */
public final class FacultyDashboard extends BaseDashboard {
    private static final long serialVersionUID = 1L;

    private TimetablePanel timetable;
    private BookingPanel bookings;
    private AttendancePanel attendance;
    private NoticePanel notices;

    public FacultyDashboard(User user, AuthService auth) {
        super(user, auth);
    }

    @Override
    public void buildTabs() {
        timetable = new TimetablePanel(user);
        bookings = new BookingPanel(user);
        attendance = new AttendancePanel(user);
        notices = new NoticePanel(user);
        addTab("Timetable", timetable, timetable::reload);
        addTab("Bookings", bookings, bookings::reload);
        addTab("Attendance", attendance, attendance::reload);
        addTab("Notices", notices, notices::reload);
    }
}
