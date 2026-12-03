package com.campus.hub.gui;

import com.campus.hub.exception.CampusException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.model.Admin;
import com.campus.hub.model.Course;
import com.campus.hub.model.CourseType;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Role;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomType;
import com.campus.hub.model.Student;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.User;
import com.campus.hub.service.AuditService;
import com.campus.hub.service.AuthService;
import com.campus.hub.storage.DataStore;
import com.campus.hub.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;

/** Admin CRUD for users, courses, rooms and student groups, one inner tab each. */
public final class ManageDataPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JTabbedPane tabs = new JTabbedPane();
    private final User admin;
    private final transient AuthService auth;
    private final BaseDashboard.ReadOnlyModel users =
            new BaseDashboard.ReadOnlyModel("Username", "Name", "Role", "E-mail", "Department / Group");
    private final BaseDashboard.ReadOnlyModel courses =
            new BaseDashboard.ReadOnlyModel("Code", "Title", "Credits", "Type", "Sessions/week", "Teacher");
    private final BaseDashboard.ReadOnlyModel rooms = new BaseDashboard.ReadOnlyModel("ID", "Name", "Capacity", "Type");
    private final BaseDashboard.ReadOnlyModel groups = new BaseDashboard.ReadOnlyModel("ID", "Name", "Size", "Courses");
    private final JTable[] tables = new JTable[4];

    public ManageDataPanel(User admin, AuthService auth) {
        super(new BorderLayout(6, 6));
        this.admin = admin;
        this.auth = auth;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        String[] names = {"Users", "Courses", "Rooms", "Groups"};
        BaseDashboard.ReadOnlyModel[] models = {users, courses, rooms, groups};
        for (int i = 0; i < 4; i++) {
            tables[i] = BaseDashboard.table(models[i]);
            tabs.addTab(names[i], new JScrollPane(tables[i]));
        }
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton add = new JButton("Add");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        add.addActionListener(e -> onAdd());
        edit.addActionListener(e -> onEdit());
        delete.addActionListener(e -> onDelete());
        buttons.add(add);
        buttons.add(edit);
        buttons.add(delete);
        add(tabs, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    public void reload() {
        DataStore s = DataStore.getInstance();
        users.setRowCount(0);
        for (User u : s.users().findAll()) {
            String extra = u instanceof Faculty ? ((Faculty) u).getDepartment()
                    : u instanceof Student ? ((Student) u).getGroup().getName() + " / " + ((Student) u).getRollNo() : "";
            users.addRow(new Object[]{u.getUsername(), u.getName(), u.getRole(), u.getEmail(), extra});
        }
        courses.setRowCount(0);
        for (Course c : s.courses().findAll()) {
            courses.addRow(new Object[]{c.getCode(), c.getTitle(), c.getCreditHours(), c.getType(),
                    c.getSessionsPerWeek(), c.getTeacher() == null ? "-" : c.getTeacher().getName()});
        }
        rooms.setRowCount(0);
        for (Room r : s.rooms().findAll()) {
            rooms.addRow(new Object[]{r.getId(), r.getName(), r.getCapacity(), r.getType()});
        }
        groups.setRowCount(0);
        for (StudentGroup g : s.groups().findAll()) {
            groups.addRow(new Object[]{g.getId(), g.getName(), g.getSize(),
                    String.join(", ", g.getCourses().stream().map(Course::getCode).toArray(String[]::new))});
        }
    }

    /** Key (first column) of the selected row in the visible inner tab, or null. */
    private String selectedKey() {
        JTable t = tables[tabs.getSelectedIndex()];
        int row = BaseDashboard.selectedRow(t);
        return row < 0 ? null : String.valueOf(t.getModel().getValueAt(row, 0));
    }

    private void onAdd() {
        try {
            switch (tabs.getSelectedIndex()) {
                case 0: addUser(); break;
                case 1: editCourse(null); break;
                case 2: editRoom(null); break;
                default: editGroup(null); break;
            }
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    private void onEdit() {
        String key = selectedKey();
        if (key == null) {
            BaseDashboard.showInfo(this, "Select a row first.");
            return;
        }
        DataStore s = DataStore.getInstance();
        try {
            switch (tabs.getSelectedIndex()) {
                case 0: editUser(s.users().findById(key)); break;
                case 1: editCourse(s.courses().findById(key)); break;
                case 2: editRoom(s.rooms().findById(key)); break;
                default: editGroup(s.groups().findById(key)); break;
            }
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    private void onDelete() {
        String key = selectedKey();
        if (key == null) {
            BaseDashboard.showInfo(this, "Select a row first.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete " + key + "?", "Delete",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        DataStore s = DataStore.getInstance();
        try {
            switch (tabs.getSelectedIndex()) {
                case 0:
                    if (key.equals(admin.getUsername())) {
                        throw new InvalidInputException("user", "You cannot delete your own account");
                    }
                    User u = s.users().findById(key);
                    if (s.courses().findAll().stream().anyMatch(c -> u.equals(c.getTeacher()))) {
                        throw new InvalidInputException("user", u.getName() + " still teaches a course");
                    }
                    s.users().delete(key);
                    break;
                case 1:
                    Course c = s.courses().findById(key);
                    if (s.groups().findAll().stream().anyMatch(g -> g.getCourses().contains(c))) {
                        throw new InvalidInputException("course", key + " is still taken by a group");
                    }
                    s.courses().delete(key);
                    break;
                case 2:
                    Room r = s.rooms().findById(key);
                    if (!s.getTimetable().findByRoom(r).isEmpty()) {
                        throw new InvalidInputException("room", key + " is used in the timetable");
                    }
                    s.rooms().delete(key);
                    break;
                default:
                    StudentGroup g = s.groups().findById(key);
                    if (s.getStudents().stream().anyMatch(st -> g.equals(st.getGroup()))) {
                        throw new InvalidInputException("group", key + " still has students");
                    }
                    s.groups().delete(key);
                    break;
            }
            AuditService.getInstance().log(admin, "DELETE", tabs.getTitleAt(tabs.getSelectedIndex()) + " " + key);
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    // ---------------------------------------------------------------- forms

    private void addUser() throws CampusException {
        DataStore s = DataStore.getInstance();
        JComboBox<Role> role = new JComboBox<>(Role.values());
        role.setSelectedItem(Role.STUDENT);
        JTextField name = new JTextField();
        JTextField username = new JTextField();
        JTextField email = new JTextField();
        JPasswordField password = new JPasswordField();
        JTextField dept = new JTextField();
        JTextField roll = new JTextField();
        JComboBox<StudentGroup> group = new JComboBox<>(s.groups().findAll().toArray(new StudentGroup[0]));
        if (!BaseDashboard.form(this, "Add user", new String[]{"Role", "Name", "Username", "E-mail", "Password",
                        "Department (faculty)", "Roll no (student)", "Group (student)"},
                new JComponent[]{role, name, username, email, password, dept, roll, group})) {
            return;
        }
        String pw = new String(password.getPassword());
        Validator.requireNonBlank(pw, "password");
        String id = UUID.randomUUID().toString().substring(0, 8);
        User u;
        switch ((Role) role.getSelectedItem()) {
            case ADMIN:
                u = new Admin(id, name.getText().trim(), username.getText().trim(), pw, email.getText().trim());
                break;
            case FACULTY:
                Validator.requireNonBlank(dept.getText(), "department");
                u = new Faculty(id, name.getText().trim(), username.getText().trim(), pw, email.getText().trim(),
                        dept.getText().trim());
                break;
            default:
                Validator.requireNonBlank(roll.getText(), "roll no");
                if (group.getSelectedItem() == null) {
                    throw new InvalidInputException("group", "Create a student group first");
                }
                u = new Student(id, name.getText().trim(), username.getText().trim(), pw, email.getText().trim(),
                        roll.getText().trim(), (StudentGroup) group.getSelectedItem());
                break;
        }
        auth.register(u);
    }

    private void editUser(User u) throws CampusException {
        DataStore s = DataStore.getInstance();
        JTextField name = new JTextField(u.getName());
        JTextField email = new JTextField(u.getEmail());
        JTextField extra = new JTextField(u instanceof Faculty ? ((Faculty) u).getDepartment()
                : u instanceof Student ? ((Student) u).getRollNo() : "");
        JComboBox<StudentGroup> group = new JComboBox<>(s.groups().findAll().toArray(new StudentGroup[0]));
        String extraLabel = u instanceof Faculty ? "Department" : u instanceof Student ? "Roll no" : "(unused)";
        if (u instanceof Student) {
            group.setSelectedItem(((Student) u).getGroup());
        } else {
            group.setEnabled(false);
        }
        if (!BaseDashboard.form(this, "Edit " + u.getUsername(), new String[]{"Name", "E-mail", extraLabel, "Group"},
                new JComponent[]{name, email, extra, group})) {
            return;
        }
        Validator.requireNonBlank(name.getText(), "name");
        Validator.requireEmail(email.getText());
        u.setName(name.getText().trim());
        u.setEmail(email.getText().trim());
        if (u instanceof Faculty) {
            Validator.requireNonBlank(extra.getText(), "department");
            ((Faculty) u).setDepartment(extra.getText().trim());
        } else if (u instanceof Student) {
            Validator.requireNonBlank(extra.getText(), "roll no");
            ((Student) u).setRollNo(extra.getText().trim());
            ((Student) u).setGroup((StudentGroup) group.getSelectedItem());
        }
        s.users().save(u);
        AuditService.getInstance().log(admin, "USER_UPDATED", u.getUsername());
    }

    private void editCourse(Course c) throws CampusException {
        DataStore s = DataStore.getInstance();
        JTextField code = new JTextField(c == null ? "" : c.getCode());
        code.setEditable(c == null);
        JTextField title = new JTextField(c == null ? "" : c.getTitle());
        JTextField credits = new JTextField(c == null ? "3" : String.valueOf(c.getCreditHours()));
        JComboBox<CourseType> type = new JComboBox<>(CourseType.values());
        JComboBox<Integer> sessions = new JComboBox<>(new Integer[]{1, 2, 3});
        List<Faculty> faculty = s.getFaculty();
        JComboBox<Faculty> teacher = new JComboBox<>(faculty.toArray(new Faculty[0]));
        if (c != null) {
            type.setSelectedItem(c.getType());
            sessions.setSelectedItem(c.getSessionsPerWeek());
            teacher.setSelectedItem(c.getTeacher());
        }
        if (!BaseDashboard.form(this, c == null ? "Add course" : "Edit " + c.getCode(),
                new String[]{"Code", "Title", "Credit hours", "Type", "Sessions per week", "Teacher"},
                new JComponent[]{code, title, credits, type, sessions, teacher})) {
            return;
        }
        Validator.requireNonBlank(code.getText(), "code");
        Validator.requireNonBlank(title.getText(), "title");
        int cr = parseInt(credits.getText(), "credit hours");
        Validator.requirePositive(cr, "credit hours");
        if (teacher.getSelectedItem() == null) {
            throw new InvalidInputException("teacher", "Every course needs a teacher");
        }
        if (c == null) {
            if (s.courses().findById(code.getText().trim()) != null) {
                throw new InvalidInputException("code", "Course " + code.getText().trim() + " already exists");
            }
            c = new Course(code.getText().trim(), title.getText().trim(), cr, (CourseType) type.getSelectedItem(),
                    (Integer) sessions.getSelectedItem(), (Faculty) teacher.getSelectedItem());
        } else {
            c.setTitle(title.getText().trim());
            c.setCreditHours(cr);
            c.setType((CourseType) type.getSelectedItem());
            c.setSessionsPerWeek((Integer) sessions.getSelectedItem());
            c.setTeacher((Faculty) teacher.getSelectedItem());
        }
        s.courses().save(c);
        AuditService.getInstance().log(admin, "COURSE_SAVED", c.getCode());
    }

    private void editRoom(Room r) throws CampusException {
        DataStore s = DataStore.getInstance();
        JTextField id = new JTextField(r == null ? "" : r.getId());
        id.setEditable(r == null);
        JTextField name = new JTextField(r == null ? "" : r.getName());
        JTextField capacity = new JTextField(r == null ? "" : String.valueOf(r.getCapacity()));
        JComboBox<RoomType> type = new JComboBox<>(RoomType.values());
        if (r != null) {
            type.setSelectedItem(r.getType());
        }
        if (!BaseDashboard.form(this, r == null ? "Add room" : "Edit " + r.getId(),
                new String[]{"ID", "Name", "Capacity", "Type"}, new JComponent[]{id, name, capacity, type})) {
            return;
        }
        Validator.requireNonBlank(id.getText(), "id");
        Validator.requireNonBlank(name.getText(), "name");
        int cap = parseInt(capacity.getText(), "capacity");
        Validator.requirePositive(cap, "capacity");
        if (r == null) {
            if (s.rooms().findById(id.getText().trim()) != null) {
                throw new InvalidInputException("id", "Room " + id.getText().trim() + " already exists");
            }
            r = new Room(id.getText().trim(), name.getText().trim(), cap, (RoomType) type.getSelectedItem());
        } else {
            r.setName(name.getText().trim());
            r.setCapacity(cap);
            r.setType((RoomType) type.getSelectedItem());
        }
        s.rooms().save(r);
        AuditService.getInstance().log(admin, "ROOM_SAVED", r.getId());
    }

    private void editGroup(StudentGroup g) throws CampusException {
        DataStore s = DataStore.getInstance();
        JTextField id = new JTextField(g == null ? "" : g.getId());
        id.setEditable(g == null);
        JTextField name = new JTextField(g == null ? "" : g.getName());
        JTextField size = new JTextField(g == null ? "" : String.valueOf(g.getSize()));
        List<Course> all = s.courses().findAll();
        JList<Course> courseList = new JList<>(all.toArray(new Course[0]));
        courseList.setVisibleRowCount(6);
        if (g != null) {
            for (Course c : g.getCourses()) {
                int i = all.indexOf(c);
                if (i >= 0) {
                    courseList.addSelectionInterval(i, i);
                }
            }
        }
        if (!BaseDashboard.form(this, g == null ? "Add group" : "Edit " + g.getId(),
                new String[]{"ID", "Name", "Size", "Courses (Ctrl+click)"},
                new JComponent[]{id, name, size, new JScrollPane(courseList)})) {
            return;
        }
        Validator.requireNonBlank(id.getText(), "id");
        Validator.requireNonBlank(name.getText(), "name");
        int n = parseInt(size.getText(), "size");
        Validator.requirePositive(n, "size");
        if (g == null) {
            if (s.groups().findById(id.getText().trim()) != null) {
                throw new InvalidInputException("id", "Group " + id.getText().trim() + " already exists");
            }
            g = new StudentGroup(id.getText().trim(), name.getText().trim(), n);
        } else {
            g.setName(name.getText().trim());
            g.setSize(n);
        }
        g.setCourses(courseList.getSelectedValuesList());
        s.groups().save(g);
        AuditService.getInstance().log(admin, "GROUP_SAVED", g.getId());
    }

    private static int parseInt(String text, String field) throws InvalidInputException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(field, field + " must be a whole number");
        }
    }
}
