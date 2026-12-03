package com.campus.hub.gui;

import com.campus.hub.engine.ExamScheduler;
import com.campus.hub.event.CampusEvent;
import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.EventType;
import com.campus.hub.exception.CampusException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.model.Exam;
import com.campus.hub.model.Exportable;
import com.campus.hub.model.Role;
import com.campus.hub.model.Student;
import com.campus.hub.model.User;
import com.campus.hub.service.AuditService;
import com.campus.hub.service.ExportService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

/** Admin generates the exam timetable; students see the exams of their group. */
public final class ExamPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final User user;
    private final BaseDashboard.ReadOnlyModel model =
            new BaseDashboard.ReadOnlyModel("Date", "Day", "Period", "Course", "Group", "Room", "Invigilator");
    private final JTable table = BaseDashboard.table(model);
    private final JTextField start = new JTextField(
            LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toString(), 10);

    public ExamPanel(User user) {
        super(new BorderLayout(6, 6));
        this.user = user;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (user.getRole() == Role.ADMIN) {
            top.add(new JLabel("Exam week starts (yyyy-mm-dd)"));
            top.add(start);
            JButton schedule = new JButton("Schedule exams");
            schedule.addActionListener(e -> onSchedule());
            top.add(schedule);
        } else {
            top.add(new JLabel("Exams of your group"));
        }
        JButton export = new JButton("Export CSV");
        export.addActionListener(e -> onExport());
        top.add(export);
        add(top, BorderLayout.NORTH);
    }

    private List<Exam> visibleExams() {
        return DataStore.getInstance().getExams().stream()
                .filter(e -> !(user instanceof Student) || e.getGroup().equals(((Student) user).getGroup()))
                .sorted(Comparator.comparing(Exam::getDate).thenComparingInt(e -> e.getSlot().getPeriod()))
                .collect(Collectors.toList());
    }

    public void reload() {
        model.setRowCount(0);
        for (Exam e : visibleExams()) {
            model.addRow(new Object[]{e.getDate(), e.getDate().getDayOfWeek(), e.getSlot().getPeriod(),
                    e.getCourse().toString(), e.getGroup().getName(), e.getRoom().getName(), e.getTeacher().getName()});
        }
    }

    private void onSchedule() {
        DataStore s = DataStore.getInstance();
        try {
            LocalDate d;
            try {
                d = LocalDate.parse(start.getText().trim());
            } catch (DateTimeParseException e) {
                throw new InvalidInputException("date", "Date must look like 2026-12-07");
            }
            ExamScheduler scheduler = new ExamScheduler(s.rooms().findAll(), s.groups().findAll(), s.getFaculty());
            List<Exam> exams = scheduler.schedule(s.courses().findAll(), d);
            s.setExams(exams);
            s.saveAll();
            AuditService.getInstance().log(user, "EXAMS_SCHEDULED", exams.size() + " exams from " + d);
            EventPublisher.getInstance().publish(CampusEvent.forRoles(EventType.EXAM_SCHEDULED,
                    "The exam timetable starting " + d + " is out", EnumSet.allOf(Role.class)));
            BaseDashboard.showInfo(this, "Scheduled " + exams.size() + " exams with no room, invigilator or group clash.");
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    private void onExport() {
        List<Exam> exams = visibleExams();
        Exportable csv = () -> "Date,Period,Course,Group,Room,Invigilator\n" + exams.stream()
                .map(e -> e.getDate() + "," + e.getSlot().getPeriod() + "," + e.getCourse().getCode() + ","
                        + e.getGroup().getName() + "," + e.getRoom().getName() + "," + e.getTeacher().getName())
                .collect(Collectors.joining("\n")) + "\n";
        Path file = Path.of("exports", "exams.csv");
        try {
            new ExportService().exportCsv(csv, file);
            AuditService.getInstance().log(user, "EXPORT", file.toString());
            BaseDashboard.showInfo(this, "Exported " + exams.size() + " exams to\n" + file.toAbsolutePath());
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
    }
}
