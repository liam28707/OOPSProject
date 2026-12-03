package com.campus.hub.gui;

import com.campus.hub.model.User;
import com.campus.hub.service.AuthService;

/** Student tabs: Timetable, Attendance, Notices, Exams. */
public final class StudentDashboard extends BaseDashboard {
    private static final long serialVersionUID = 1L;

    private TimetablePanel timetable;
    private AttendancePanel attendance;
    private NoticePanel notices;
    private ExamPanel exams;

    public StudentDashboard(User user, AuthService auth) {
        super(user, auth);
    }

    @Override
    public void buildTabs() {
        timetable = new TimetablePanel(user);
        attendance = new AttendancePanel(user);
        notices = new NoticePanel(user);
        exams = new ExamPanel(user);
        addTab("Timetable", timetable, timetable::reload);
        addTab("Attendance", attendance, attendance::reload);
        addTab("Notices", notices, notices::reload);
        addTab("Exams", exams, exams::reload);
    }
}
