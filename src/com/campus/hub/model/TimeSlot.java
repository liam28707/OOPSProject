package com.campus.hub.model;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Immutable (day, period) pair. The working week size lives here. */
public final class TimeSlot implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Monday to Friday. */
    public static final int DAYS = 5;
    /** Periods per day. */
    public static final int PERIODS = 6;

    private static final List<TimeSlot> ALL;

    static {
        List<TimeSlot> all = new ArrayList<>();
        for (int d = 0; d < DAYS; d++) {
            for (int p = 1; p <= PERIODS; p++) {
                all.add(new TimeSlot(DayOfWeek.of(d + 1), p));
            }
        }
        ALL = Collections.unmodifiableList(all);
    }

    private final DayOfWeek day;
    private final int period;

    public TimeSlot(DayOfWeek day, int period) {
        if (day.getValue() > DAYS || period < 1 || period > PERIODS) {
            throw new IllegalArgumentException("Slot outside the working week: " + day + " P" + period);
        }
        this.day = day;
        this.period = period;
    }

    /** All 30 slots of the week, Monday P1 first. */
    public static List<TimeSlot> all() {
        return ALL;
    }

    public DayOfWeek getDay() {
        return day;
    }

    public int getPeriod() {
        return period;
    }

    public boolean isAdjacentTo(TimeSlot other) {
        return other != null && day == other.day && Math.abs(period - other.period) == 1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TimeSlot)) {
            return false;
        }
        TimeSlot t = (TimeSlot) o;
        return day == t.day && period == t.period;
    }

    @Override
    public int hashCode() {
        return Objects.hash(day, period);
    }

    @Override
    public String toString() {
        return day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " P" + period;
    }
}
