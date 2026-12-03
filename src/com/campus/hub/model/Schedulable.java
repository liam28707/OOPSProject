package com.campus.hub.model;

/** Anything placed in a room at a slot with a responsible teacher (classes and exams). */
public interface Schedulable {
    TimeSlot getSlot();

    Room getRoom();

    Faculty getTeacher();
}
