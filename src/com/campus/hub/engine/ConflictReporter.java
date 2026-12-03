package com.campus.hub.engine;

import com.campus.hub.constraint.Constraint;
import com.campus.hub.constraint.ConstraintSet;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Timetable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Checks a whole timetable: each entry against all the others. */
public class ConflictReporter {

    public List<Conflict> report(Timetable timetable, ConstraintSet constraints) {
        List<Conflict> out = new ArrayList<>();
        for (ClassEntry e : timetable.getEntries()) {
            Timetable rest = timetable.without(e);
            for (Constraint c : constraints.getConstraints()) {
                if (!c.isSatisfied(e, rest)) {
                    out.add(new Conflict(e, c.getName(), c.getViolationMessage(e)));
                }
            }
        }
        return out;
    }

    public String toText(List<Conflict> conflicts) {
        if (conflicts.isEmpty()) {
            return "No conflicts.";
        }
        return conflicts.stream().map(Conflict::toString).collect(Collectors.joining("\n"));
    }
}
