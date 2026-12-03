package com.campus.hub.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campus.hub.constraint.ConstraintSet;
import com.campus.hub.exception.GenerationFailedException;
import com.campus.hub.model.Course;
import com.campus.hub.model.CourseType;
import com.campus.hub.model.Exam;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomType;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.Timetable;
import com.campus.hub.storage.DataStore;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TimetableGeneratorTest {
    @TempDir
    Path dir;
    private DataStore store;

    @BeforeEach
    void setUp() throws Exception {
        store = DataStore.initialize(dir);
    }

    @Test
    void demoDatasetSolvesWithZeroViolations() throws Exception {
        List<SessionRequest> requests = TimetableGenerator.buildRequests(store.groups().findAll());
        assertEquals(29, requests.size());
        long start = System.nanoTime();
        Timetable t = new TimetableGenerator(ConstraintSet.defaultSet(), store.rooms().findAll()).generate(requests);
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertEquals(requests.size(), t.size());
        assertTrue(new ConflictReporter().report(t, ConstraintSet.defaultSet()).isEmpty());
        assertTrue(ms < 5000, "generation took " + ms + " ms");
    }

    @Test
    void overConstrainedInputThrows() {
        Faculty f = new Faculty("FX", "Busy Teacher", "fx", "x", "fx@campus.edu", "CS");
        f.setAvailability(Set.of(new TimeSlot(DayOfWeek.MONDAY, 1)));
        Course c = new Course("X1", "Impossible", 3, CourseType.LECTURE, 2, f);
        StudentGroup g = new StudentGroup("GX", "GX", 30);
        g.addCourse(c);
        Room r = new Room("RX", "RX", 40, RoomType.LECTURE_HALL);
        TimetableGenerator gen = new TimetableGenerator(ConstraintSet.defaultSet(), List.of(r));
        GenerationFailedException ex = assertThrows(GenerationFailedException.class,
                () -> gen.generate(TimetableGenerator.buildRequests(List.of(g))));
        assertTrue(ex.getHardestSession().contains("X1"), ex.getMessage());
    }

    @Test
    void stressInputHitsNodeLimit() {
        List<SessionRequest> stress = stressRequests(store.groups().findAll());
        TimetableGenerator gen = new TimetableGenerator(ConstraintSet.defaultSet(), store.rooms().findAll(), 20_000);
        assertThrows(GenerationFailedException.class, () -> gen.generate(stress));
    }

    @Test
    void cancelStopsTheSearch() {
        List<SessionRequest> stress = stressRequests(store.groups().findAll());
        TimetableGenerator gen = new TimetableGenerator(ConstraintSet.defaultSet(), store.rooms().findAll(), Long.MAX_VALUE);
        Thread canceller = new Thread(() -> {
            try {
                Thread.sleep(200);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            gen.cancel();
        });
        canceller.start();
        GenerationFailedException ex = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertThrows(GenerationFailedException.class, () -> gen.generate(stress)));
        assertTrue(ex.getMessage().contains("cancelled"), ex.getMessage());
    }

    @Test
    void examSchedulerAvoidsClashes() throws Exception {
        ExamScheduler scheduler = new ExamScheduler(store.rooms().findAll(), store.groups().findAll(), store.getFaculty());
        List<Exam> exams = scheduler.schedule(store.courses().findAll(), LocalDate.of(2026, 12, 7));
        assertEquals(11, exams.size());
        Set<String> groupDays = new HashSet<>();
        Set<String> roomSlots = new HashSet<>();
        for (Exam e : exams) {
            assertTrue(groupDays.add(e.getGroup().getId() + e.getDate()), "two exams on one day");
            assertTrue(roomSlots.add(e.getRoom().getId() + e.getSlot()), "room clash");
            assertTrue(!e.getTeacher().equals(e.getCourse().getTeacher()), "teacher invigilates own exam");
            assertTrue(e.getRoom().fits(e.getGroup().getSize()));
        }
    }

    /** Every session three times over: CS-2A would need 33 periods in a 30-slot week. */
    static List<SessionRequest> stressRequests(List<StudentGroup> groups) {
        List<SessionRequest> out = new ArrayList<>();
        for (int copy = 0; copy < 3; copy++) {
            out.addAll(TimetableGenerator.buildRequests(groups));
        }
        return out;
    }
}
