package com.campus.hub.engine;

import com.campus.hub.constraint.ConstraintSet;
import com.campus.hub.constraint.GroupClashConstraint;
import com.campus.hub.constraint.RoomCapacityConstraint;
import com.campus.hub.constraint.RoomClashConstraint;
import com.campus.hub.constraint.TeacherClashConstraint;
import com.campus.hub.exception.GenerationFailedException;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Course;
import com.campus.hub.model.Exam;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Room;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.Timetable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Schedules one exam per (course, group) over the five weekdays from the start date, two sittings
 * a day (periods 1 and 4). Reuses the constraint engine: each exam is checked as a ClassEntry whose
 * teacher is the invigilator, against room clash, invigilator clash, group clash and capacity.
 * Extra exam rules: one exam per group per day; the invigilator is not the course teacher.
 */
public class ExamScheduler {
    private static final int[] EXAM_PERIODS = {1, 4};

    private final ConstraintSet constraints = new ConstraintSet();
    private final List<Room> rooms;
    private final List<StudentGroup> groups;
    private final List<Faculty> faculty;

    public ExamScheduler(List<Room> rooms, List<StudentGroup> groups, List<Faculty> faculty) {
        constraints.add(new RoomCapacityConstraint());
        constraints.add(new RoomClashConstraint());
        constraints.add(new TeacherClashConstraint());
        constraints.add(new GroupClashConstraint());
        this.rooms = new ArrayList<>(rooms);
        this.rooms.sort(Comparator.comparingInt(Room::getCapacity)); // smallest room that fits
        this.groups = List.copyOf(groups);
        this.faculty = List.copyOf(faculty);
    }

    public List<Exam> schedule(List<Course> courses, LocalDate startDate) throws GenerationFailedException {
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate d = startDate; days.size() < TimeSlot.DAYS; d = d.plusDays(1)) {
            if (d.getDayOfWeek().getValue() <= TimeSlot.DAYS) {
                days.add(d);
            }
        }
        Timetable placed = new Timetable();
        Set<String> groupDay = new HashSet<>();
        List<Exam> exams = new ArrayList<>();
        int rotation = 0;
        for (StudentGroup g : groups) {
            for (Course c : g.getCourses()) {
                if (!courses.contains(c)) {
                    continue;
                }
                Exam exam = null;
                for (int d = 0; d < days.size() && exam == null; d++) {
                    LocalDate date = days.get(d);
                    if (groupDay.contains(g.getId() + date)) {
                        continue; // one exam per group per day
                    }
                    DayOfWeek dow = date.getDayOfWeek();
                    for (int p : EXAM_PERIODS) {
                        exam = tryPlace(c, g, new TimeSlot(dow, p), date, placed, rotation++);
                        if (exam != null) {
                            groupDay.add(g.getId() + date);
                            break;
                        }
                    }
                }
                if (exam == null) {
                    String who = c.getCode() + " for " + g.getName();
                    throw new GenerationFailedException("Could not schedule the exam of " + who, who);
                }
                exams.add(exam);
            }
        }
        return exams;
    }

    private Exam tryPlace(Course c, StudentGroup g, TimeSlot slot, LocalDate date, Timetable placed, int rotation) {
        for (Room room : rooms) {
            for (int i = 0; i < faculty.size(); i++) {
                Faculty inv = faculty.get((rotation + i) % faculty.size()); // share invigilation duty
                if (inv.equals(c.getTeacher())) {
                    continue;
                }
                ClassEntry asEntry = new ClassEntry(c, g, room, inv, slot);
                if (constraints.isFeasible(asEntry, placed)) {
                    placed.add(asEntry);
                    return new Exam(c, g, room, slot, inv, date);
                }
            }
        }
        return null;
    }
}
