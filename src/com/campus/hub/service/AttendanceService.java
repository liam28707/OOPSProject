package com.campus.hub.service;

import com.campus.hub.event.CampusEvent;
import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.EventType;
import com.campus.hub.exception.DataStorageException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.exception.UnauthorizedActionException;
import com.campus.hub.model.AttendanceRecord;
import com.campus.hub.model.Course;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Student;
import com.campus.hub.storage.DataStore;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Attendance marking and the 75% shortage rule. */
public class AttendanceService {
    private final DataStore store;
    private final EventPublisher publisher;
    private final double threshold = 75.0;

    public AttendanceService(DataStore store, EventPublisher publisher) {
        this.store = store;
        this.publisher = publisher;
    }

    /** Saves one day's attendance. Only the course's teacher may mark it. */
    public void mark(Faculty faculty, Course course, LocalDate date, Map<Student, Boolean> presence)
            throws UnauthorizedActionException, InvalidInputException, DataStorageException {
        if (course == null || !faculty.equals(course.getTeacher())) {
            throw new UnauthorizedActionException("You cannot mark attendance for this course");
        }
        if (date == null || presence.isEmpty()) {
            throw new InvalidInputException("attendance", "Pick a date and at least one student");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new InvalidInputException("date", "Attendance cannot be marked for a future date");
        }
        for (Map.Entry<Student, Boolean> e : presence.entrySet()) {
            store.attendance().save(new AttendanceRecord(e.getKey(), course, date, e.getValue()));
        }
        AuditService.getInstance().log(faculty, "ATTENDANCE_MARKED", course.getCode() + " " + date
                + " (" + presence.size() + " students)");
        for (Student s : presence.keySet()) {
            double pct = percentage(s, course);
            if (pct < threshold) {
                publisher.publish(CampusEvent.forUser(EventType.ATTENDANCE_SHORTAGE,
                        String.format("Your attendance in %s is %.0f%% (below %.0f%%)", course.getCode(), pct, threshold), s));
            }
        }
    }

    /** Percentage of classes attended; 100 when nothing has been recorded yet. */
    public double percentage(Student student, Course course) {
        List<AttendanceRecord> recs = records(student, course);
        if (recs.isEmpty()) {
            return 100.0;
        }
        long present = recs.stream().filter(AttendanceRecord::isPresent).count();
        return present * 100.0 / recs.size();
    }

    /** Classes recorded for this student and course. */
    public int sessionsRecorded(Student student, Course course) {
        return records(student, course).size();
    }

    public List<Student> shortageList(Course course) {
        return store.attendance().findAll().stream().filter(r -> r.getCourse().equals(course))
                .map(AttendanceRecord::getStudent).distinct()
                .filter(s -> percentage(s, course) < threshold).collect(Collectors.toList());
    }

    public double getThreshold() {
        return threshold;
    }

    private List<AttendanceRecord> records(Student student, Course course) {
        return store.attendance().findAll().stream()
                .filter(r -> r.getStudent().equals(student) && r.getCourse().equals(course))
                .collect(Collectors.toList());
    }
}
