package com.campus.hub.storage;

import com.campus.hub.exception.DataStorageException;
import com.campus.hub.model.Admin;
import com.campus.hub.model.AttendanceRecord;
import com.campus.hub.model.ClassEntry;
import com.campus.hub.model.Course;
import com.campus.hub.model.CourseType;
import com.campus.hub.model.Exam;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Notice;
import com.campus.hub.model.Role;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomBooking;
import com.campus.hub.model.RoomType;
import com.campus.hub.model.Student;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.Timetable;
import com.campus.hub.model.User;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Singleton holding every repository plus the timetable and exam list.
 * Each entity type has its own .dat file under the data directory.
 */
public final class DataStore {
    public static final String DEFAULT_PASSWORD = "pass123";
    private static DataStore instance;

    private final Path dataDir;
    private final FileRepository<User> users;
    private final FileRepository<Course> courses;
    private final FileRepository<Room> rooms;
    private final FileRepository<StudentGroup> groups;
    private final FileRepository<RoomBooking> bookings;
    private final FileRepository<Notice> notices;
    private final FileRepository<AttendanceRecord> attendance;
    private Timetable timetable = new Timetable();
    private ArrayList<Exam> exams = new ArrayList<>();

    private DataStore(Path dataDir) {
        this.dataDir = dataDir;
        users = new FileRepository<>(dataDir.resolve("users.dat"), User::getUsername);
        courses = new FileRepository<>(dataDir.resolve("courses.dat"), Course::getCode);
        rooms = new FileRepository<>(dataDir.resolve("rooms.dat"), Room::getId);
        groups = new FileRepository<>(dataDir.resolve("groups.dat"), StudentGroup::getId);
        bookings = new FileRepository<>(dataDir.resolve("bookings.dat"), RoomBooking::getId);
        notices = new FileRepository<>(dataDir.resolve("notices.dat"), Notice::getId);
        attendance = new FileRepository<>(dataDir.resolve("attendance.dat"), AttendanceRecord::key);
    }

    /** Opens (or re-opens) the store at {@code dir}; seeds the demo data when it is empty. */
    public static synchronized DataStore initialize(Path dir) throws DataStorageException {
        DataStore store = new DataStore(dir);
        store.loadAll();
        if (store.users.findAll().isEmpty()) {
            store.seedDemoData();
        }
        instance = store;
        return store;
    }

    /** The current store; opens {@code data/} on first use. */
    public static synchronized DataStore getInstance() {
        if (instance == null) {
            try {
                initialize(Path.of("data"));
            } catch (DataStorageException e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
        }
        return instance;
    }

    public void loadAll() throws DataStorageException {
        for (FileRepository<?> repo : List.of(users, courses, rooms, groups, bookings, notices, attendance)) {
            repo.load();
        }
        Timetable t = FileRepository.readObject(dataDir.resolve("timetable.dat"));
        timetable = t == null ? new Timetable() : t;
        ArrayList<Exam> e = FileRepository.readObject(dataDir.resolve("exams.dat"));
        exams = e == null ? new ArrayList<>() : e;
        relink();
    }

    /**
     * Each .dat file is deserialized separately, so the same course or teacher arrives as several
     * copies. Point the important references back at the single copy held by its own repository.
     */
    private void relink() {
        for (Course c : courses.findAll()) {
            if (c.getTeacher() != null && users.findById(c.getTeacher().getUsername()) instanceof Faculty) {
                c.setTeacher((Faculty) users.findById(c.getTeacher().getUsername()));
            }
        }
        for (StudentGroup g : groups.findAll()) {
            g.setCourses(g.getCourses().stream().map(c -> orElse(courses.findById(c.getCode()), c))
                    .collect(Collectors.toList()));
        }
        for (User u : users.findAll()) {
            if (u instanceof Student && ((Student) u).getGroup() != null) {
                Student s = (Student) u;
                s.setGroup(orElse(groups.findById(s.getGroup().getId()), s.getGroup()));
            }
        }
        Timetable fixed = new Timetable();
        for (ClassEntry e : timetable.getEntries()) {
            Course c = orElse(courses.findById(e.getCourse().getCode()), e.getCourse());
            StudentGroup g = orElse(groups.findById(e.getGroup().getId()), e.getGroup());
            Room r = orElse(rooms.findById(e.getRoom().getId()), e.getRoom());
            User t = users.findById(e.getTeacher().getUsername());
            fixed.add(new ClassEntry(c, g, r, t instanceof Faculty ? (Faculty) t : e.getTeacher(), e.getSlot()));
        }
        timetable = fixed;
    }

    private static <T> T orElse(T found, T fallback) {
        return found != null ? found : fallback;
    }

    public void saveAll() throws DataStorageException {
        for (FileRepository<?> repo : List.of(users, courses, rooms, groups, bookings, notices, attendance)) {
            repo.flush();
        }
        FileRepository.writeObject(dataDir.resolve("timetable.dat"), timetable);
        FileRepository.writeObject(dataDir.resolve("exams.dat"), exams);
    }

    /** Demo dataset of DESIGN.md section 8. Every login uses the password {@value #DEFAULT_PASSWORD}. */
    public void seedDemoData() throws DataStorageException {
        String pw = DEFAULT_PASSWORD;
        users.save(new Admin("A1", "Campus Admin", "admin", pw, "admin@campus.edu"));
        Faculty f1 = new Faculty("F1", "Dr. Asha Rao", "faculty1", pw, "faculty1@campus.edu", "Computer Science");
        Faculty f2 = new Faculty("F2", "Dr. Vikram Mehta", "faculty2", pw, "faculty2@campus.edu", "Computer Science");
        Faculty f3 = new Faculty("F3", "Dr. Neha Iyer", "faculty3", pw, "faculty3@campus.edu", "Mathematics");
        Faculty f4 = new Faculty("F4", "Dr. Rahul Sen", "faculty4", pw, "faculty4@campus.edu", "Electrical");
        Faculty f5 = new Faculty("F5", "Dr. Meera Das", "faculty5", pw, "faculty5@campus.edu", "Electrical");
        // Two teachers have restricted availability so the availability rule is visible in the demo.
        Set<TimeSlot> noFriday = new HashSet<>(TimeSlot.all());
        noFriday.removeIf(s -> s.getDay() == DayOfWeek.FRIDAY);
        f3.setAvailability(noFriday);
        Set<TimeSlot> lateMonday = new HashSet<>(TimeSlot.all());
        lateMonday.removeIf(s -> s.getDay() == DayOfWeek.MONDAY && s.getPeriod() <= 2);
        f5.setAvailability(lateMonday);
        for (Faculty f : List.of(f1, f2, f3, f4, f5)) {
            users.save(f);
        }

        for (Room r : List.of(new Room("LH-101", "LH-101", 70, RoomType.LECTURE_HALL),
                new Room("LH-102", "LH-102", 60, RoomType.LECTURE_HALL),
                new Room("LH-103", "LH-103", 50, RoomType.LECTURE_HALL),
                new Room("LAB-1", "LAB-1", 60, RoomType.LAB),
                new Room("LAB-2", "LAB-2", 40, RoomType.LAB),
                new Room("SEM-1", "SEM-1", 40, RoomType.SEMINAR))) {
            rooms.save(r);
        }

        Course cs201 = new Course("CS201", "Data Structures", 3, CourseType.LECTURE, 3, f1);
        Course cs202 = new Course("CS202", "Object-Oriented Programming", 3, CourseType.LECTURE, 3, f2);
        Course cs203 = new Course("CS203L", "OOP Lab", 1, CourseType.LAB, 2, f2);
        Course ma201 = new Course("MA201", "Discrete Mathematics", 3, CourseType.LECTURE, 3, f3);
        Course cs204 = new Course("CS204", "Database Systems", 3, CourseType.LECTURE, 3, f1);
        Course hs201 = new Course("HS201", "Technical Writing", 2, CourseType.LECTURE, 2, f5);
        Course ee201 = new Course("EE201", "Circuit Theory", 3, CourseType.LECTURE, 3, f4);
        Course ee202 = new Course("EE202L", "Circuits Lab", 1, CourseType.LAB, 2, f4);
        Course ee203 = new Course("EE203", "Signals and Systems", 3, CourseType.LECTURE, 3, f5);
        for (Course c : List.of(cs201, cs202, cs203, ma201, cs204, hs201, ee201, ee202, ee203)) {
            courses.save(c);
        }

        StudentGroup cs2a = new StudentGroup("CS-2A", "CS-2A", 60);
        StudentGroup cs2b = new StudentGroup("CS-2B", "CS-2B", 45);
        StudentGroup ee2a = new StudentGroup("EE-2A", "EE-2A", 35);
        List.of(cs201, cs202, cs203, ma201).forEach(cs2a::addCourse);  // 11 sessions
        List.of(cs204, ma201, hs201).forEach(cs2b::addCourse);         // 8 sessions
        List.of(ee201, ee202, ee203, hs201).forEach(ee2a::addCourse);  // 10 sessions
        for (StudentGroup g : List.of(cs2a, cs2b, ee2a)) {
            groups.save(g);
        }

        String[] names = {"Aarav Shah", "Diya Kapoor", "Kabir Nair", "Isha Verma", "Rohan Gupta",
                "Ananya Joshi", "Arjun Reddy", "Sara Khan", "Dev Patel"};
        StudentGroup[] groupOf = {cs2a, cs2a, cs2a, cs2b, cs2b, cs2b, ee2a, ee2a, ee2a};
        for (int i = 0; i < names.length; i++) {
            String username = "student" + (i + 1);
            users.save(new Student("S" + (i + 1), names[i], username, pw, username + "@campus.edu",
                    groupOf[i].getId() + "-" + String.format("%02d", i % 3 + 1), groupOf[i]));
        }

        notices.save(new Notice("N1", "Welcome to Smart Campus Hub",
                "The timetable for this semester will be published here. Check your notifications.",
                users.findById("admin"), LocalDateTime.now(), null));
        notices.save(new Notice("N2", "Faculty meeting",
                "All faculty: department meeting on Friday after period 4 in SEM-1.",
                users.findById("admin"), LocalDateTime.now(), Role.FACULTY));
        saveAll();
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Repository<User> users() {
        return users;
    }

    public Repository<Course> courses() {
        return courses;
    }

    public Repository<Room> rooms() {
        return rooms;
    }

    public Repository<StudentGroup> groups() {
        return groups;
    }

    public Repository<RoomBooking> bookings() {
        return bookings;
    }

    public Repository<Notice> notices() {
        return notices;
    }

    public Repository<AttendanceRecord> attendance() {
        return attendance;
    }

    public List<Faculty> getFaculty() {
        return users.findAll().stream().filter(u -> u instanceof Faculty).map(u -> (Faculty) u)
                .collect(Collectors.toList());
    }

    public List<Student> getStudents() {
        return users.findAll().stream().filter(u -> u instanceof Student).map(u -> (Student) u)
                .collect(Collectors.toList());
    }

    public Timetable getTimetable() {
        return timetable;
    }

    public void setTimetable(Timetable timetable) {
        this.timetable = timetable;
    }

    public List<Exam> getExams() {
        return List.copyOf(exams);
    }

    public void setExams(List<Exam> list) {
        exams = new ArrayList<>(list);
    }
}
