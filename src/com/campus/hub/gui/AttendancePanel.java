package com.campus.hub.gui;

import com.campus.hub.event.EventPublisher;
import com.campus.hub.exception.CampusException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.model.Course;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Student;
import com.campus.hub.model.User;
import com.campus.hub.service.AttendanceService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Faculty: tick attendance and see the shortage list. Student: percentages per course, red under 75%. */
public final class AttendancePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final User user;
    private final JTable table;
    private final DefaultTableModel model;
    private final JLabel shortage = new JLabel(" ");
    private final JComboBox<Course> course = new JComboBox<>();
    private final JTextField date = new JTextField(LocalDate.now().toString(), 10);
    private final transient AttendanceService service =
            new AttendanceService(DataStore.getInstance(), EventPublisher.getInstance());
    private final transient List<Student> rows = new ArrayList<>();
    private final int percentColumn;

    public AttendancePanel(User user) {
        super(new BorderLayout(6, 6));
        this.user = user;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        shortage.setForeground(new Color(0xC62828));
        if (user instanceof Faculty) {
            model = new TickModel();
            percentColumn = 4;
            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
            top.add(new JLabel("Course"));
            top.add(course);
            top.add(new JLabel("Date (yyyy-mm-dd)"));
            top.add(date);
            course.addActionListener(e -> loadStudents());
            add(top, BorderLayout.NORTH);
            JButton save = new JButton("Save attendance");
            save.addActionListener(e -> onSave());
            JPanel south = new JPanel(new BorderLayout());
            south.add(save, BorderLayout.WEST);
            south.add(shortage, BorderLayout.SOUTH);
            add(south, BorderLayout.SOUTH);
        } else {
            model = new BaseDashboard.ReadOnlyModel("Course", "Title", "Classes recorded", "Attendance %");
            percentColumn = 3;
            add(shortage, BorderLayout.NORTH);
        }
        table = BaseDashboard.table(model);
        table.setDefaultRenderer(Object.class, new PercentRenderer(percentColumn, service.getThreshold()));
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void reload() {
        if (user instanceof Faculty) {
            Object selected = course.getSelectedItem();
            course.removeAllItems();
            DataStore.getInstance().courses().findAll().stream()
                    .filter(c -> user.equals(c.getTeacher())).forEach(course::addItem);
            if (selected != null) {
                course.setSelectedItem(selected);
            }
            loadStudents();
            showShortages();
        } else {
            Student s = (Student) user;
            model.setRowCount(0);
            List<String> low = new ArrayList<>();
            for (Course c : s.getGroup().getCourses()) {
                double pct = service.percentage(s, c);
                model.addRow(new Object[]{c.getCode(), c.getTitle(), service.sessionsRecorded(s, c),
                        String.format("%.1f", pct)});
                if (pct < service.getThreshold()) {
                    low.add(c.getCode());
                }
            }
            shortage.setText(low.isEmpty() ? "Your attendance is above 75% in every course."
                    : "Attendance shortage (below 75%) in: " + String.join(", ", low));
            shortage.setForeground(low.isEmpty() ? new Color(0x2E7D32) : new Color(0xC62828));
        }
    }

    /** Students of every group that takes the selected course, all ticked present by default. */
    private void loadStudents() {
        Course c = (Course) course.getSelectedItem();
        model.setRowCount(0);
        rows.clear();
        if (c == null) {
            return;
        }
        for (Student s : DataStore.getInstance().getStudents()) {
            if (s.getGroup() != null && s.getGroup().getCourses().contains(c)) {
                rows.add(s);
                model.addRow(new Object[]{s.getRollNo(), s.getName(), s.getGroup().getName(), Boolean.TRUE,
                        String.format("%.1f", service.percentage(s, c))});
            }
        }
    }

    private void onSave() {
        Course c = (Course) course.getSelectedItem();
        try {
            LocalDate d;
            try {
                d = LocalDate.parse(date.getText().trim());
            } catch (DateTimeParseException e) {
                throw new InvalidInputException("date", "Date must look like 2026-11-28");
            }
            Map<Student, Boolean> presence = new LinkedHashMap<>();
            for (int i = 0; i < rows.size(); i++) {
                presence.put(rows.get(i), (Boolean) model.getValueAt(i, 3));
            }
            service.mark((Faculty) user, c, d, presence);
            int n = service.shortageList(c).size();
            BaseDashboard.showInfo(this, "Saved. " + n + " student(s) are below 75%.");
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        loadStudents();
        showShortages();
    }

    private void showShortages() {
        Course c = (Course) course.getSelectedItem();
        if (c == null) {
            shortage.setText("You do not teach any course.");
            return;
        }
        List<Student> low = service.shortageList(c);
        shortage.setText(low.isEmpty() ? "No student is below 75% in " + c.getCode()
                : "Below 75% in " + c.getCode() + ": " + low.stream()
                .map(s -> String.format("%s (%.0f%%)", s.getName(), service.percentage(s, c)))
                .collect(Collectors.joining(", ")));
    }

    /** Faculty table: only the Present column is editable and shows a tick box. */
    private static final class TickModel extends DefaultTableModel {
        private static final long serialVersionUID = 1L;

        TickModel() {
            super(new String[]{"Roll no", "Name", "Group", "Present", "Attendance %"}, 0);
        }

        @Override
        public Class<?> getColumnClass(int col) {
            return col == 3 ? Boolean.class : Object.class;
        }

        @Override
        public boolean isCellEditable(int row, int col) {
            return col == 3;
        }
    }

    /** Paints the percentage cell red when it is under the threshold. */
    private static final class PercentRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final int column;
        private final double threshold;

        PercentRenderer(int column, double threshold) {
            this.column = column;
            this.threshold = threshold;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus,
                                                       int row, int col) {
            super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            boolean low = false;
            if (t.convertColumnIndexToModel(col) == column && value != null) {
                low = Double.parseDouble(value.toString()) < threshold;
            }
            setBackground(low ? new Color(0xFFCDD2) : selected ? t.getSelectionBackground() : Color.WHITE);
            setForeground(low ? new Color(0xB71C1C) : selected ? t.getSelectionForeground() : Color.BLACK);
            return this;
        }
    }
}
