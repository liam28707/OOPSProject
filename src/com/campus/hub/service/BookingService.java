package com.campus.hub.service;

import com.campus.hub.event.CampusEvent;
import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.EventType;
import com.campus.hub.exception.BookingConflictException;
import com.campus.hub.exception.DataStorageException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.exception.UnauthorizedActionException;
import com.campus.hub.model.Admin;
import com.campus.hub.model.BookingStatus;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Role;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomBooking;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.User;
import com.campus.hub.storage.DataStore;
import com.campus.hub.util.Validator;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

/** Room booking requests and their approval workflow. */
public class BookingService {
    private final DataStore store;
    private final EventPublisher publisher;

    public BookingService(DataStore store, EventPublisher publisher) {
        this.store = store;
        this.publisher = publisher;
    }

    public RoomBooking request(Faculty faculty, Room room, TimeSlot slot, String purpose)
            throws InvalidInputException, BookingConflictException, DataStorageException {
        if (faculty == null || room == null || slot == null) {
            throw new InvalidInputException("booking", "Room and slot are required");
        }
        Validator.requireNonBlank(purpose, "purpose");
        checkFree(room, slot);
        RoomBooking b = new RoomBooking(nextId(), faculty, room, slot, purpose.trim());
        store.bookings().save(b);
        publisher.publish(CampusEvent.forRoles(EventType.BOOKING_REQUESTED,
                faculty.getName() + " requests " + room.getName() + " at " + slot, EnumSet.of(Role.ADMIN)));
        AuditService.getInstance().log(faculty, "BOOKING_REQUESTED", b.getId() + " " + room.getName() + " " + slot);
        return b;
    }

    public void approve(String id, Admin admin)
            throws InvalidInputException, BookingConflictException, DataStorageException {
        RoomBooking b = pendingBooking(id);
        checkFree(b.getRoom(), b.getSlot()); // the slot may have been taken since the request
        b.approve(admin);
        store.bookings().save(b);
        decided(b, admin, "approved");
    }

    public void reject(String id, Admin admin, String reason) throws InvalidInputException, DataStorageException {
        Validator.requireNonBlank(reason, "reason");
        RoomBooking b = pendingBooking(id);
        b.reject(admin, reason.trim());
        store.bookings().save(b);
        decided(b, admin, "rejected (" + reason.trim() + ")");
    }

    /** The requester or an admin may cancel a pending or approved booking. */
    public void cancel(String id, User user)
            throws InvalidInputException, UnauthorizedActionException, DataStorageException {
        RoomBooking b = find(id);
        if (user.getRole() != Role.ADMIN && !user.equals(b.getRequester())) {
            throw new UnauthorizedActionException("Only the requester or an admin can cancel this booking");
        }
        if (!b.isActive()) {
            throw new InvalidInputException("status", "A " + b.getStatus() + " booking cannot be cancelled");
        }
        b.cancel();
        store.bookings().save(b);
        AuditService.getInstance().log(user, "BOOKING_CANCELLED", b.getId());
    }

    /** Free when no class and no approved booking uses the room at that slot. */
    public boolean isFree(Room room, TimeSlot slot) {
        return clashesWith(room, slot).isEmpty();
    }

    public List<RoomBooking> pending() {
        return store.bookings().findAll().stream()
                .filter(b -> b.getStatus() == BookingStatus.PENDING).collect(Collectors.toList());
    }

    private List<String> clashesWith(Room room, TimeSlot slot) {
        List<String> out = new ArrayList<>();
        for (ClassEntry e : store.getTimetable().findByRoom(room)) {
            if (e.getSlot().equals(slot)) {
                out.add(room.getName() + " has class " + e.getCourse().getCode() + " at " + slot);
            }
        }
        for (RoomBooking b : store.bookings().findAll()) {
            if (b.getStatus() == BookingStatus.APPROVED && b.getRoom().equals(room) && b.getSlot().equals(slot)) {
                out.add(room.getName() + " is booked by " + b.getRequester().getName() + " at " + slot);
            }
        }
        return out;
    }

    private void checkFree(Room room, TimeSlot slot) throws BookingConflictException {
        List<String> clashes = clashesWith(room, slot);
        if (!clashes.isEmpty()) {
            throw new BookingConflictException("Room already booked at that time", clashes);
        }
    }

    private RoomBooking find(String id) throws InvalidInputException {
        RoomBooking b = store.bookings().findById(id);
        if (b == null) {
            throw new InvalidInputException("id", "No booking " + id);
        }
        return b;
    }

    private RoomBooking pendingBooking(String id) throws InvalidInputException {
        RoomBooking b = find(id);
        if (b.getStatus() != BookingStatus.PENDING) {
            throw new InvalidInputException("status", "Booking " + id + " is already " + b.getStatus());
        }
        return b;
    }

    private void decided(RoomBooking b, Admin admin, String verdict) {
        publisher.publish(CampusEvent.forUser(EventType.BOOKING_DECIDED,
                "Your booking of " + b.getRoom().getName() + " at " + b.getSlot() + " was " + verdict, b.getRequester()));
        AuditService.getInstance().log(admin, "BOOKING_" + b.getStatus(), b.getId());
    }

    private String nextId() {
        int n = store.bookings().findAll().size() + 1;
        while (store.bookings().findById("B" + n) != null) {
            n++;
        }
        return "B" + n;
    }
}
