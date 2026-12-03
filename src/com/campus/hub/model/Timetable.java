package com.campus.hub.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** The weekly timetable: a list of placed classes. */
public class Timetable implements Exportable, Serializable {
    private static final long serialVersionUID = 1L;

    private final ArrayList<ClassEntry> entries = new ArrayList<>();

    public void add(ClassEntry entry) {
        entries.add(entry);
    }

    public boolean remove(ClassEntry entry) {
        return entries.remove(entry);
    }

    public List<ClassEntry> getEntries() {
        return List.copyOf(entries);
    }

    public List<ClassEntry> findByTeacher(Faculty teacher) {
        return entries.stream().filter(e -> e.getTeacher().equals(teacher)).collect(Collectors.toList());
    }

    public List<ClassEntry> findByGroup(StudentGroup group) {
        return entries.stream().filter(e -> e.getGroup().equals(group)).collect(Collectors.toList());
    }

    public List<ClassEntry> findByRoom(Room room) {
        return entries.stream().filter(e -> e.getRoom().equals(room)).collect(Collectors.toList());
    }

    /** A copy of this timetable without one entry (used to re-check an entry against the rest). */
    public Timetable without(ClassEntry entry) {
        Timetable t = new Timetable();
        boolean skipped = false;
        for (ClassEntry e : entries) {
            if (!skipped && e.equals(entry)) {
                skipped = true;
            } else {
                t.add(e);
            }
        }
        return t;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int size() {
        return entries.size();
    }

    @Override
    public String toCsv() {
        StringBuilder sb = new StringBuilder("Day,Period,Course,Title,Group,Room,Teacher\n");
        entries.stream()
                .sorted(Comparator.comparing((ClassEntry e) -> e.getSlot().getDay())
                        .thenComparingInt(e -> e.getSlot().getPeriod()))
                .forEach(e -> sb.append(e.getSlot().getDay()).append(',')
                        .append(e.getSlot().getPeriod()).append(',')
                        .append(e.getCourse().getCode()).append(',')
                        .append(csv(e.getCourse().getTitle())).append(',')
                        .append(e.getGroup().getName()).append(',')
                        .append(e.getRoom().getName()).append(',')
                        .append(csv(e.getTeacher().getName())).append('\n'));
        return sb.toString();
    }

    private static String csv(String s) {
        return s.contains(",") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
