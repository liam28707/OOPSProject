package com.campus.hub.gui;

import com.campus.hub.model.User;
import com.campus.hub.service.AuthService;

/** Admin tabs: Timetable, Manage Data, Bookings, Notices, Exams, Utilization, Audit. */
public final class AdminDashboard extends BaseDashboard {
    private static final long serialVersionUID = 1L;

    private TimetablePanel timetable;
    private ManageDataPanel manage;
    private BookingPanel bookings;
    private NoticePanel notices;
    private ExamPanel exams;
    private UtilizationChartPanel chart;
    private AuditLogPanel audit;

    public AdminDashboard(User user, AuthService auth) {
        super(user, auth);
    }

    @Override
    public void buildTabs() {
        timetable = new TimetablePanel(user);
        manage = new ManageDataPanel(user, auth);
        bookings = new BookingPanel(user);
        notices = new NoticePanel(user);
        exams = new ExamPanel(user);
        chart = new UtilizationChartPanel();
        audit = new AuditLogPanel();
        addTab("Timetable", timetable, timetable::reload);
        addTab("Manage Data", manage, manage::reload);
        addTab("Bookings", bookings, bookings::reload);
        addTab("Notices", notices, notices::reload);
        addTab("Exams", exams, exams::reload);
        addTab("Utilization", chart, chart::reload);
        addTab("Audit", audit, audit::refresh);
    }
}
