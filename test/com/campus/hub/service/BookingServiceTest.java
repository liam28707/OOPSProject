package com.campus.hub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.EventType;
import com.campus.hub.exception.BookingConflictException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.exception.UnauthorizedActionException;
import com.campus.hub.model.Admin;
import com.campus.hub.model.BookingStatus;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Course;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomBooking;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.storage.DataStore;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BookingServiceTest {
    @TempDir
    Path dir;
    private DataStore store;
    private BookingService service;
    private Faculty f1;
    private Faculty f2;
    private Admin admin;
    private Room room;
    private final TimeSlot slot = new TimeSlot(DayOfWeek.WEDNESDAY, 3);
    private final List<EventType> events = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        store = DataStore.initialize(dir);
        EventPublisher publisher = new EventPublisher();
        publisher.subscribe(e -> events.add(e.getType()));
        service = new BookingService(store, publisher);
        f1 = (Faculty) store.users().findById("faculty1");
        f2 = (Faculty) store.users().findById("faculty2");
        admin = (Admin) store.users().findById("admin");
        room = store.rooms().findById("SEM-1");
    }

    @Test
    void freeSlotIsAccepted() throws Exception {
        RoomBooking b = service.request(f1, room, slot, "Extra class");
        assertEquals(BookingStatus.PENDING, b.getStatus());
        assertEquals(List.of(b.getId()), service.pending().stream().map(RoomBooking::getId).toList());
        assertEquals(List.of(EventType.BOOKING_REQUESTED), events);
    }

    @Test
    void takenSlotIsRejected() throws Exception {
        Course c = store.courses().findById("CS201");
        store.getTimetable().add(new ClassEntry(c, store.groups().findById("CS-2A"), room, slot));
        BookingConflictException ex = assertThrows(BookingConflictException.class,
                () -> service.request(f1, room, slot, "Extra class"));
        assertTrue(ex.getViolations().get(0).contains("CS201"));
        assertFalse(service.isFree(room, slot));
    }

    @Test
    void approveRechecksTheSlot() throws Exception {
        RoomBooking first = service.request(f1, room, slot, "Extra class");
        RoomBooking second = service.request(f2, room, slot, "Seminar");
        service.approve(first.getId(), admin);
        assertEquals(BookingStatus.APPROVED, store.bookings().findById(first.getId()).getStatus());
        assertTrue(events.contains(EventType.BOOKING_DECIDED));
        // the slot was taken between request and approval
        assertThrows(BookingConflictException.class, () -> service.approve(second.getId(), admin));
        assertThrows(BookingConflictException.class, () -> service.request(f2, room, slot, "Again"));
    }

    @Test
    void rejectNeedsAReason() throws Exception {
        RoomBooking b = service.request(f1, room, slot, "Extra class");
        assertThrows(InvalidInputException.class, () -> service.reject(b.getId(), admin, "  "));
        service.reject(b.getId(), admin, "Room under maintenance");
        RoomBooking saved = store.bookings().findById(b.getId());
        assertEquals(BookingStatus.REJECTED, saved.getStatus());
        assertEquals("Room under maintenance", saved.getRejectReason());
    }

    @Test
    void onlyRequesterOrAdminCancels() throws Exception {
        RoomBooking b = service.request(f1, room, slot, "Extra class");
        assertThrows(UnauthorizedActionException.class, () -> service.cancel(b.getId(), f2));
        service.cancel(b.getId(), f1);
        assertEquals(BookingStatus.CANCELLED, store.bookings().findById(b.getId()).getStatus());
    }
}
