package com.campus.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campus.hub.command.CommandManager;
import com.campus.hub.command.MoveClassCommand;
import com.campus.hub.constraint.ConstraintSet;
import com.campus.hub.engine.ConflictReporter;
import com.campus.hub.engine.TimetableGenerator;
import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.NotificationInbox;
import com.campus.hub.model.Admin;
import com.campus.hub.model.BookingStatus;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Course;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Role;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomBooking;
import com.campus.hub.model.Student;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.Timetable;
import com.campus.hub.service.AttendanceService;
import com.campus.hub.service.AuthService;
import com.campus.hub.service.BookingService;
import com.campus.hub.storage.DataStore;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End-to-end run of the main workflow without opening any window. */
class SmokeTest {
    @TempDir
    Path dir;

    @Test
    void fullWorkflowSurvivesSaveAndReload() throws Exception {
        DataStore store = DataStore.initialize(dir);
        EventPublisher publisher = new EventPublisher();
        AuthService auth = new AuthService(store);

        // 1. login as admin and generate
        Admin admin = (Admin) auth.login("admin", "pass123");
        Timetable tt = new TimetableGenerator(ConstraintSet.defaultSet(), store.rooms().findAll())
                .generate(TimetableGenerator.buildRequests(store.groups().findAll()));
        store.setTimetable(tt);
        assertTrue(new ConflictReporter().report(tt, ConstraintSet.defaultSet()).isEmpty());

        // 2. move one class to a slot that breaks no rule, then undo and redo
        Set<ClassEntry> generated = new HashSet<>(tt.getEntries());
        ClassEntry before = tt.getEntries().get(0);
        ClassEntry after = null;
        for (TimeSlot s : TimeSlot.all()) {
            ClassEntry c = before.withSlot(s);
            if (!s.equals(before.getSlot()) && ConstraintSet.defaultSet().violations(c, tt.without(before)).isEmpty()) {
                after = c;
                break;
            }
        }
        assertNotNull(after, "no legal move found");
        CommandManager manager = new CommandManager();
        manager.run(new MoveClassCommand(tt, before, after));
        Set<ClassEntry> moved = new HashSet<>(tt.getEntries());
        manager.undo();
        assertEquals(generated, new HashSet<>(tt.getEntries()));
        manager.redo();
        assertEquals(moved, new HashSet<>(tt.getEntries()));
        auth.logout();

        // 3. faculty requests a free room, admin approves; the faculty is notified
        Faculty f1 = (Faculty) auth.login("faculty1", "pass123");
        NotificationInbox inbox = new NotificationInbox(f1);
        publisher.subscribe(inbox);
        BookingService bookings = new BookingService(store, publisher);
        Room room = null;
        TimeSlot slot = null;
        for (TimeSlot s : TimeSlot.all()) {
            for (Room r : store.rooms().findAll()) {
                if (room == null && bookings.isFree(r, s)) {
                    room = r;
                    slot = s;
                }
            }
        }
        RoomBooking b = bookings.request(f1, room, slot, "Revision class");
        auth.logout();
        auth.login("admin", "pass123");
        bookings.approve(b.getId(), admin);
        assertEquals(1, inbox.unreadCount());

        // 4. faculty marks attendance; an absent student falls below 75% and is alerted
        Course cs201 = store.courses().findById("CS201");
        Student s1 = (Student) store.users().findById("student1");
        Student s2 = (Student) store.users().findById("student2");
        NotificationInbox s1Inbox = new NotificationInbox(s1);
        publisher.subscribe(s1Inbox);
        Map<Student, Boolean> presence = new LinkedHashMap<>();
        presence.put(s1, false);
        presence.put(s2, true);
        AttendanceService attendance = new AttendanceService(store, publisher);
        attendance.mark(f1, cs201, LocalDate.now().minusDays(1), presence);
        assertEquals(0.0, attendance.percentage(s1, cs201));
        assertEquals(1, s1Inbox.unreadCount());

        // 5. save, reload from disk, compare
        store.saveAll();
        DataStore reloaded = DataStore.initialize(dir);
        assertEquals(moved, new HashSet<>(reloaded.getTimetable().getEntries()));
        assertEquals(BookingStatus.APPROVED, reloaded.bookings().findById(b.getId()).getStatus());
        assertEquals(2, reloaded.attendance().findAll().size());
        assertEquals(0.0, new AttendanceService(reloaded, publisher)
                .percentage((Student) reloaded.users().findById("student1"), reloaded.courses().findById("CS201")));
        assertEquals(store.users().findAll(), reloaded.users().findAll());
        assertEquals(Role.ADMIN, new AuthService(reloaded).login("admin", "pass123").getRole());
    }
}
