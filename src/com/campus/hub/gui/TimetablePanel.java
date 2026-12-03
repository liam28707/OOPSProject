package com.campus.hub.gui;

import com.campus.hub.command.AddClassCommand;
import com.campus.hub.command.Command;
import com.campus.hub.command.CommandManager;
import com.campus.hub.command.MoveClassCommand;
import com.campus.hub.command.RemoveClassCommand;
import com.campus.hub.constraint.ConstraintSet;
import com.campus.hub.engine.Conflict;
import com.campus.hub.engine.ConflictReporter;
import com.campus.hub.engine.GenerationTask;
import com.campus.hub.engine.SessionRequest;
import com.campus.hub.engine.TimetableGenerator;
import com.campus.hub.event.CampusEvent;
import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.EventType;
import com.campus.hub.exception.CampusException;
import com.campus.hub.exception.ClashException;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Course;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Role;
import com.campus.hub.model.Room;
import com.campus.hub.model.Student;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.Timetable;
import com.campus.hub.model.User;
import com.campus.hub.service.AuditService;
import com.campus.hub.service.ExportService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Weekly grid (rows = periods 1-6, columns = Mon-Fri) for one group, teacher or room.
 * Admins generate, edit (with live clash checks), undo and redo; everyone can export.
 */
public final class TimetablePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {"Period", "Mon", "Tue", "Wed", "Thu", "Fri"};

    private final User user;
    private final JTable table;
    private final BaseDashboard.ReadOnlyModel model = new BaseDashboard.ReadOnlyModel(COLUMNS);
    private final transient CommandManager manager = new CommandManager();
    private final JComboBox<Filter> filter = new JComboBox<>();
    private final JLabel status = new JLabel(" ");
    private final JButton undoButton = new JButton("Undo");
    private final JButton redoButton = new JButton("Redo");
    private final transient Set<ClassEntry> clashing = new HashSet<>();

    /** One option of the filter box: a group, a teacher or a room. */
    private static final class Filter {
        final String label;
        final Object value;

        Filter(String label, Object value) {
            this.label = label;
            this.value = value;
        }

        boolean matches(ClassEntry e) {
            return value.equals(e.getGroup()) || value.equals(e.getTeacher()) || value.equals(e.getRoom());
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public TimetablePanel(User user) {
        super(new BorderLayout(6, 6));
        this.user = user;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table = BaseDashboard.table(model);
        table.setAutoCreateRowSorter(false);
        table.setCellSelectionEnabled(true);
        table.setRowHeight(72);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new CellRenderer(clashing));
        table.getColumnModel().getColumn(0).setMaxWidth(60);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Show timetable for:"));
        top.add(filter);
        filter.addActionListener(e -> reload());
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (user.getRole() == Role.ADMIN) {
            buttons.add(button("Generate", this::onGenerate));
            buttons.add(button("Stress test", this::onStressTest));
            buttons.add(button("Edit class", this::onCellEdit));
            buttons.add(button("Add class", this::onAdd));
            buttons.add(button("Remove class", this::onRemove));
            undoButton.addActionListener(e -> onUndo());
            redoButton.addActionListener(e -> onRedo());
            buttons.add(undoButton);
            buttons.add(redoButton);
            table.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        onCellEdit();
                    }
                }
            });
        }
        if (user instanceof Faculty) {
            buttons.add(button("My availability", this::onAvailability));
        }
        buttons.add(button("Export CSV", this::onExport));
        JPanel south = new JPanel(new BorderLayout());
        south.add(buttons, BorderLayout.NORTH);
        south.add(status, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
        showFor(user);
    }

    private static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    /** Fills the filter with what this user may look at; their own timetable is selected first. */
    public void showFor(User u) {
        DataStore store = DataStore.getInstance();
        filter.removeAllItems();
        if (u instanceof Student) {
            filter.addItem(new Filter("Group " + ((Student) u).getGroup().getName(), ((Student) u).getGroup()));
        } else {
            if (u instanceof Faculty) {
                filter.addItem(new Filter("Teacher " + u.getName() + " (me)", u));
            }
            store.groups().findAll().forEach(g -> filter.addItem(new Filter("Group " + g.getName(), g)));
            store.getFaculty().stream().filter(f -> !f.equals(u))
                    .forEach(f -> filter.addItem(new Filter("Teacher " + f.getName(), f)));
            store.rooms().findAll().forEach(r -> filter.addItem(new Filter("Room " + r.getName(), r)));
        }
    }

    /** Redraws the grid from the stored timetable. */
    public void reload() {
        Filter f = (Filter) filter.getSelectedItem();
        Timetable tt = DataStore.getInstance().getTimetable();
        clashing.clear();
        for (Conflict c : new ConflictReporter().report(tt, ConstraintSet.defaultSet())) {
            clashing.add(c.getEntry());
        }
        model.setRowCount(0);
        for (int p = 1; p <= TimeSlot.PERIODS; p++) {
            Object[] row = new Object[COLUMNS.length];
            row[0] = "P" + p;
            model.addRow(row);
        }
        if (f != null) {
            for (ClassEntry e : tt.getEntries()) {
                if (f.matches(e)) {
                    model.setValueAt(e, e.getSlot().getPeriod() - 1, e.getSlot().getDay().getValue());
                }
            }
        }
        undoButton.setEnabled(manager.canUndo());
        redoButton.setEnabled(manager.canRedo());
        undoButton.setToolTipText(manager.peekUndo());
        status.setText(tt.size() + " classes in the timetable" + (clashing.isEmpty() ? ", no clashes"
                : ", " + clashing.size() + " involved in clashes (red border)"));
    }

    // ---------------------------------------------------------------- generation

    private void onGenerate() {
        List<SessionRequest> requests = TimetableGenerator.buildRequests(DataStore.getInstance().groups().findAll());
        runGeneration(requests, "Generating timetable");
    }

    /** Demo of the failure path: every session three times over cannot fit into a 30-slot week. */
    private void onStressTest() {
        List<StudentGroup> groups = DataStore.getInstance().groups().findAll();
        List<SessionRequest> requests = TimetableGenerator.buildRequests(groups);
        requests.addAll(TimetableGenerator.buildRequests(groups));
        requests.addAll(TimetableGenerator.buildRequests(groups));
        runGeneration(requests, "Stress test (" + requests.size() + " sessions)");
    }

    private void runGeneration(List<SessionRequest> requests, String title) {
        DataStore store = DataStore.getInstance();
        TimetableGenerator generator = new TimetableGenerator(ConstraintSet.defaultSet(), store.rooms().findAll());
        GenerationProgressDialog dialog = new GenerationProgressDialog(SwingUtilities.getWindowAncestor(this), title);
        long start = System.currentTimeMillis();
        GenerationTask task = new GenerationTask(generator, requests, dialog::setProgress, (result, error) -> {
            dialog.dispose();
            if (error == null) {
                store.setTimetable(result);
                manager.clear();
                try {
                    store.saveAll();
                } catch (CampusException e) {
                    BaseDashboard.showError(this, e);
                }
                AuditService.getInstance().log(user, "TIMETABLE_GENERATED", result.size() + " classes");
                EventPublisher.getInstance().publish(CampusEvent.forRoles(EventType.TIMETABLE_CHANGED,
                        "A new timetable has been published", EnumSet.allOf(Role.class)));
                reload();
                BaseDashboard.showInfo(this, "Placed " + result.size() + " classes with no clashes in "
                        + (System.currentTimeMillis() - start) + " ms (" + generator.getNodeCount() + " search steps).");
            } else {
                AuditService.getInstance().log(user, "GENERATION_FAILED", error.getMessage());
                BaseDashboard.showError(this, error);
            }
        });
        dialog.setCancelAction(() -> task.cancel(true));
        task.execute();
        dialog.setVisible(true);
    }

    // ---------------------------------------------------------------- manual editing

    private ClassEntry selectedEntry() {
        int row = table.getSelectedRow();
        int col = table.getSelectedColumn();
        if (row < 0 || col < 1) {
            return null;
        }
        Object v = model.getValueAt(row, col);
        return v instanceof ClassEntry ? (ClassEntry) v : null;
    }

    private void onCellEdit() {
        ClassEntry before = selectedEntry();
        if (before == null) {
            BaseDashboard.showInfo(this, "Select a class in the grid first.");
            return;
        }
        JComboBox<DayOfWeek> day = BaseDashboard.dayCombo();
        JComboBox<Integer> period = BaseDashboard.periodCombo();
        JComboBox<Room> room = new JComboBox<>(DataStore.getInstance().rooms().findAll().toArray(new Room[0]));
        day.setSelectedItem(before.getSlot().getDay());
        period.setSelectedItem(before.getSlot().getPeriod());
        room.setSelectedItem(before.getRoom());
        if (!BaseDashboard.form(this, "Move " + before.getCourse().getCode() + " (" + before.getGroup() + ")",
                new String[]{"Day", "Period", "Room"}, new JComponent[]{day, period, room})) {
            return;
        }
        ClassEntry after = before.withSlot(new TimeSlot((DayOfWeek) day.getSelectedItem(), (Integer) period.getSelectedItem()))
                .withRoom((Room) room.getSelectedItem());
        Timetable tt = DataStore.getInstance().getTimetable();
        apply(new MoveClassCommand(tt, before, after), after, tt.without(before), "TIMETABLE_EDIT");
    }

    private void onAdd() {
        DataStore store = DataStore.getInstance();
        JComboBox<StudentGroup> group = new JComboBox<>(store.groups().findAll().toArray(new StudentGroup[0]));
        JComboBox<Course> course = new JComboBox<>(store.courses().findAll().toArray(new Course[0]));
        JComboBox<Room> room = new JComboBox<>(store.rooms().findAll().toArray(new Room[0]));
        JComboBox<DayOfWeek> day = BaseDashboard.dayCombo();
        JComboBox<Integer> period = BaseDashboard.periodCombo();
        Filter f = (Filter) filter.getSelectedItem();
        if (f != null && f.value instanceof StudentGroup) {
            group.setSelectedItem(f.value);
        }
        if (table.getSelectedRow() >= 0 && table.getSelectedColumn() >= 1) {
            period.setSelectedItem(table.getSelectedRow() + 1);
            day.setSelectedItem(DayOfWeek.of(table.getSelectedColumn()));
        }
        if (!BaseDashboard.form(this, "Add class", new String[]{"Group", "Course", "Room", "Day", "Period"},
                new JComponent[]{group, course, room, day, period})) {
            return;
        }
        ClassEntry entry = new ClassEntry((Course) course.getSelectedItem(), (StudentGroup) group.getSelectedItem(),
                (Room) room.getSelectedItem(), new TimeSlot((DayOfWeek) day.getSelectedItem(), (Integer) period.getSelectedItem()));
        Timetable tt = store.getTimetable();
        apply(new AddClassCommand(tt, entry), entry, tt, "TIMETABLE_EDIT");
    }

    private void onRemove() {
        ClassEntry e = selectedEntry();
        if (e == null) {
            BaseDashboard.showInfo(this, "Select a class in the grid first.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Remove " + e + "?", "Remove class",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            run(new RemoveClassCommand(DataStore.getInstance().getTimetable(), e), "TIMETABLE_EDIT");
        }
    }

    /** Checks the candidate against every constraint; a rejected edit leaves the grid unchanged. */
    private void apply(Command command, ClassEntry candidate, Timetable others, String action) {
        try {
            List<String> violations = ConstraintSet.defaultSet().violations(candidate, others);
            if (!violations.isEmpty()) {
                throw new ClashException("This edit was rejected because it breaks "
                        + violations.size() + " rule(s):", violations);
            }
            run(command, action);
        } catch (ClashException e) {
            BaseDashboard.showError(this, e);
            reload();
        }
    }

    private void run(Command command, String action) {
        manager.run(command);
        changed(action, command.getDescription());
    }

    private void onUndo() {
        String what = manager.peekUndo();
        manager.undo();
        changed("TIMETABLE_UNDO", what);
    }

    private void onRedo() {
        manager.redo();
        changed("TIMETABLE_REDO", manager.peekUndo());
    }

    private void changed(String action, String details) {
        try {
            DataStore.getInstance().saveAll();
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        AuditService.getInstance().log(user, action, String.valueOf(details));
        EventPublisher.getInstance().publish(CampusEvent.forRoles(EventType.TIMETABLE_CHANGED,
                "Timetable changed: " + details, EnumSet.allOf(Role.class)));
        reload();
    }

    // ---------------------------------------------------------------- availability and export

    private void onAvailability() {
        Faculty f = (Faculty) user;
        JPanel grid = new JPanel(new GridLayout(TimeSlot.PERIODS + 1, TimeSlot.DAYS + 1, 4, 4));
        grid.add(new JLabel(""));
        for (int d = 1; d <= TimeSlot.DAYS; d++) {
            grid.add(new JLabel(COLUMNS[d]));
        }
        JCheckBox[][] boxes = new JCheckBox[TimeSlot.PERIODS][TimeSlot.DAYS];
        for (int p = 1; p <= TimeSlot.PERIODS; p++) {
            grid.add(new JLabel("P" + p));
            for (int d = 1; d <= TimeSlot.DAYS; d++) {
                boxes[p - 1][d - 1] = new JCheckBox("", f.isAvailable(new TimeSlot(DayOfWeek.of(d), p)));
                grid.add(boxes[p - 1][d - 1]);
            }
        }
        if (JOptionPane.showConfirmDialog(this, grid, "Tick the slots you can teach", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Set<TimeSlot> slots = new HashSet<>();
        for (int p = 1; p <= TimeSlot.PERIODS; p++) {
            for (int d = 1; d <= TimeSlot.DAYS; d++) {
                if (boxes[p - 1][d - 1].isSelected()) {
                    slots.add(new TimeSlot(DayOfWeek.of(d), p));
                }
            }
        }
        try {
            f.setAvailability(slots);
            DataStore.getInstance().users().save(f);
            AuditService.getInstance().log(user, "AVAILABILITY_SET", slots.size() + " slots");
            reload();
            BaseDashboard.showInfo(this, "Availability saved (" + slots.size() + " of 30 slots). "
                    + "It applies to the next generated timetable.");
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
    }

    private void onExport() {
        Filter f = (Filter) filter.getSelectedItem();
        if (f == null) {
            return;
        }
        Timetable view = new Timetable();
        DataStore.getInstance().getTimetable().getEntries().stream().filter(f::matches).forEach(view::add);
        String name = f.label.replace(" (me)", "").replaceAll("[^A-Za-z0-9-]+", "_");
        Path file = Path.of("exports", "timetable_" + name + ".csv");
        try {
            new ExportService().exportCsv(view, file);
            AuditService.getInstance().log(user, "EXPORT", file.toString());
            BaseDashboard.showInfo(this, "Exported " + view.size() + " classes to\n" + file.toAbsolutePath());
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
    }

    /** Draws a class in its course colour; classes involved in a clash get a red border. */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final transient Set<ClassEntry> clashing;

        CellRenderer(Set<ClassEntry> clashing) {
            this.clashing = clashing;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus,
                                                       int row, int col) {
            super.getTableCellRendererComponent(t, "", selected, focus, row, col);
            setVerticalAlignment(TOP);
            setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
            if (value instanceof ClassEntry) {
                ClassEntry e = (ClassEntry) value;
                setText("<html><b>" + e.getCourse().getCode() + "</b> " + e.getGroup().getName()
                        + "<br>" + e.getRoom().getName() + "<br><small>" + e.getTeacher().getName() + "</small></html>");
                setToolTipText(e.getCourse().getTitle());
                setBackground(selected ? BaseDashboard.colorFor(e.getCourse()).darker() : BaseDashboard.colorFor(e.getCourse()));
                if (clashing.contains(e)) {
                    setBorder(BorderFactory.createLineBorder(Color.RED, 3));
                }
            } else {
                setText(value == null ? "" : value.toString());
                setToolTipText(null);
                setBackground(col == 0 ? new Color(0xECEFF1) : (selected ? new Color(0xBBDEFB) : Color.WHITE));
            }
            return this;
        }
    }
}
