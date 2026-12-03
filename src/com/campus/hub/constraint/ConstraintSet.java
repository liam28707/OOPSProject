package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;
import java.util.ArrayList;
import java.util.List;

/**
 * An ordered collection of constraints. To add a new rule, write one class and
 * register it in {@link #defaultSet()} (open/closed principle).
 */
public class ConstraintSet {
    private final List<Constraint> constraints = new ArrayList<>();

    public void add(Constraint constraint) {
        constraints.add(constraint);
    }

    public List<Constraint> getConstraints() {
        return List.copyOf(constraints);
    }

    /** True when every constraint accepts the candidate (stops at the first failure). */
    public boolean isFeasible(ClassEntry candidate, Timetable timetable) {
        for (Constraint c : constraints) {
            if (!c.isSatisfied(candidate, timetable)) {
                return false;
            }
        }
        return true;
    }

    /** Messages for every constraint the candidate breaks; empty when feasible. */
    public List<String> violations(ClassEntry candidate, Timetable timetable) {
        List<String> out = new ArrayList<>();
        for (Constraint c : constraints) {
            if (!c.isSatisfied(candidate, timetable)) {
                out.add(c.getViolationMessage(candidate));
            }
        }
        return out;
    }

    /** The seven hard constraints of the timetable. Cheap static checks come first. */
    public static ConstraintSet defaultSet() {
        ConstraintSet set = new ConstraintSet();
        set.add(new RoomCapacityConstraint());
        set.add(new RoomTypeConstraint());
        set.add(new TeacherAvailabilityConstraint());
        set.add(new TeacherClashConstraint());
        set.add(new GroupClashConstraint());
        set.add(new RoomClashConstraint());
        set.add(new MaxConsecutiveConstraint(3));
        return set;
    }
}
