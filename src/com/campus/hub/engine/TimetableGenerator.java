package com.campus.hub.engine;

import com.campus.hub.constraint.ConstraintSet;
import com.campus.hub.exception.GenerationFailedException;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Course;
import com.campus.hub.model.Room;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.Timetable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.IntConsumer;

/**
 * Backtracking timetable generator with MRV ordering, a node limit and cooperative cancel.
 * Worst case is exponential in the number of sessions; the heuristics keep the demo fast.
 */
public class TimetableGenerator {
    /** The demo needs about 30 steps; the stress input hits this limit in a few seconds. */
    public static final long DEFAULT_NODE_LIMIT = 50_000;

    private final ConstraintSet constraints;
    private final List<Room> rooms;
    private final List<TimeSlot> slots = TimeSlot.all();
    private final long nodeLimit;
    private volatile boolean cancelled;

    private List<SessionRequest> ordered;
    private Timetable current;
    private long nodeCount;
    private int deepest;
    private IntConsumer progressListener = p -> { };

    public TimetableGenerator(ConstraintSet constraints, List<Room> rooms) {
        this(constraints, rooms, DEFAULT_NODE_LIMIT);
    }

    public TimetableGenerator(ConstraintSet constraints, List<Room> rooms, long nodeLimit) {
        this.constraints = constraints;
        this.rooms = List.copyOf(rooms);
        this.nodeLimit = nodeLimit;
    }

    /** One request per weekly session of every course of every group. */
    public static List<SessionRequest> buildRequests(List<StudentGroup> groups) {
        List<SessionRequest> out = new ArrayList<>();
        for (StudentGroup g : groups) {
            for (Course c : g.getCourses()) {
                for (int s = 1; s <= c.getSessionsPerWeek(); s++) {
                    out.add(new SessionRequest(c, g, s));
                }
            }
        }
        return out;
    }

    /** Receives progress 0-100 (share of sessions placed at the deepest point reached). */
    public void setProgressListener(IntConsumer listener) {
        this.progressListener = listener;
    }

    public Timetable generate(List<SessionRequest> requests) throws GenerationFailedException {
        if (requests.isEmpty()) {
            throw new GenerationFailedException("Nothing to schedule: no group has any course", "-");
        }
        // MRV: count the static candidates of each request on an empty timetable,
        // then take the requests with the fewest options first.
        Timetable empty = new Timetable();
        PriorityQueue<SessionRequest> queue = new PriorityQueue<>(
                Comparator.comparingInt((SessionRequest r) -> r.candidateCount)
                        .thenComparing(r -> r.getGroup().getId())
                        .thenComparing(r -> r.getCourse().getCode())
                        .thenComparingInt(SessionRequest::getSessionNo));
        for (SessionRequest r : requests) {
            r.candidateCount = candidates(r, empty).size();
            if (r.candidateCount == 0) {
                throw new GenerationFailedException("No room and slot can ever host " + r
                        + " (check capacity, room type and teacher availability)", r.toString());
            }
            queue.add(r);
        }
        ordered = new ArrayList<>();
        while (!queue.isEmpty()) {
            ordered.add(queue.poll());
        }
        current = new Timetable();
        nodeCount = 0;
        deepest = 0;

        if (backtrack(0)) {
            progressListener.accept(100);
            return current;
        }
        String hardest = ordered.get(Math.min(deepest, ordered.size() - 1)).toString();
        throw new GenerationFailedException("No clash-free timetable exists; could not place " + hardest, hardest);
    }

    private boolean backtrack(int i) throws GenerationFailedException {
        if (i == ordered.size()) {
            return true;
        }
        if (i > deepest) {
            deepest = i;
            progressListener.accept(i * 100 / ordered.size());
        }
        SessionRequest request = ordered.get(i);
        for (ClassEntry candidate : candidates(request, current)) {
            nodeCount++;
            if (cancelled || Thread.currentThread().isInterrupted()) {
                throw new GenerationFailedException("Generation cancelled", request.toString());
            }
            if (nodeCount > nodeLimit) {
                String hardest = ordered.get(deepest).toString();
                throw new GenerationFailedException("Search limit of " + nodeLimit
                        + " steps reached; hardest session: " + hardest, hardest);
            }
            current.add(candidate);
            if (backtrack(i + 1)) {
                return true;
            }
            current.remove(candidate); // undo the placement and try the next candidate
        }
        return false;
    }

    /**
     * Every Room x TimeSlot pair that satisfies all constraints against {@code placed}.
     * Value ordering: slots on the group's least-busy day come first (a second session of the
     * same course on one day counts heavily), then its least-used period. This spreads classes
     * across the week instead of stacking them on Monday morning.
     */
    private List<ClassEntry> candidates(SessionRequest r, Timetable placed) {
        int[] perDay = new int[TimeSlot.DAYS];
        int[] perPeriod = new int[TimeSlot.PERIODS + 1];
        for (ClassEntry e : placed.findByGroup(r.getGroup())) {
            perDay[e.getSlot().getDay().getValue() - 1] += e.getCourse().equals(r.getCourse()) ? 10 : 1;
            perPeriod[e.getSlot().getPeriod()]++;
        }
        List<ClassEntry> out = new ArrayList<>();
        for (TimeSlot slot : slots) {
            for (Room room : rooms) {
                ClassEntry e = new ClassEntry(r.getCourse(), r.getGroup(), room, slot);
                if (constraints.isFeasible(e, placed)) {
                    out.add(e);
                }
            }
        }
        out.sort(Comparator.comparingInt((ClassEntry e) -> perDay[e.getSlot().getDay().getValue() - 1])
                .thenComparingInt(e -> perPeriod[e.getSlot().getPeriod()]));
        return out;
    }

    /** Asks a running search to stop at its next step. */
    public void cancel() {
        cancelled = true;
    }

    public long getNodeCount() {
        return nodeCount;
    }
}
