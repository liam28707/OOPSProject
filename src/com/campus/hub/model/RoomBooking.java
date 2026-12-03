package com.campus.hub.model;

import java.io.Serializable;

/** A faculty request to use a room at a slot (see booking state diagram). */
public class RoomBooking implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final Faculty requester;
    private final Room room;
    private final TimeSlot slot;
    private final String purpose;
    private BookingStatus status = BookingStatus.PENDING;
    private Admin decidedBy;
    private String rejectReason;

    public RoomBooking(String id, Faculty requester, Room room, TimeSlot slot, String purpose) {
        this.id = id;
        this.requester = requester;
        this.room = room;
        this.slot = slot;
        this.purpose = purpose;
    }

    public void approve(Admin admin) {
        status = BookingStatus.APPROVED;
        decidedBy = admin;
    }

    public void reject(Admin admin, String reason) {
        status = BookingStatus.REJECTED;
        decidedBy = admin;
        rejectReason = reason;
    }

    public void cancel() {
        status = BookingStatus.CANCELLED;
    }

    /** Pending or approved bookings are still "live". */
    public boolean isActive() {
        return status == BookingStatus.PENDING || status == BookingStatus.APPROVED;
    }

    public String getId() {
        return id;
    }

    public Faculty getRequester() {
        return requester;
    }

    public Room getRoom() {
        return room;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public String getPurpose() {
        return purpose;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Admin getDecidedBy() {
        return decidedBy;
    }

    public String getRejectReason() {
        return rejectReason;
    }
}
