package com.campus.hub.constraint;

import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** No teacher or group has more than {@code maxConsecutive} back-to-back periods. */
public class MaxConsecutiveConstraint extends AbstractConstraint {
    private final int maxConsecutive;

    public MaxConsecutiveConstraint(int maxConsecutive) {
        super("Max consecutive periods");
        this.maxConsecutive = maxConsecutive;
    }

    @Override
    public boolean isSatisfied(ClassEntry candidate, Timetable timetable) {
        return runLength(candidate, timetable.findByTeacher(candidate.getTeacher())) <= maxConsecutive
                && runLength(candidate, timetable.findByGroup(candidate.getGroup())) <= maxConsecutive;
    }

    /**
     * Length of the unbroken run of busy periods that the candidate would sit in:
     * walk outwards from the candidate's period on the same day while periods are busy.
     */
    private static int runLength(ClassEntry candidate, List<ClassEntry> sameOwner) {
        Set<Integer> busy = new HashSet<>();
        for (ClassEntry e : sameOwner) {
            if (e.getSlot().getDay() == candidate.getSlot().getDay()) {
                busy.add(e.getSlot().getPeriod());
            }
        }
        int p = candidate.getSlot().getPeriod();
        int run = 1;
        for (int q = p - 1; busy.contains(q); q--) {
            run++;
        }
        for (int q = p + 1; busy.contains(q); q++) {
            run++;
        }
        return run;
    }

    @Override
    public String getViolationMessage(ClassEntry c) {
        return name + ": " + c.getTeacher().getName() + " or group " + c.getGroup().getName()
                + " would have more than " + maxConsecutive + " classes in a row around " + c.getSlot();
    }
}
