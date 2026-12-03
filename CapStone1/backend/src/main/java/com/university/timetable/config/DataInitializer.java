package com.university.timetable.config;

import com.university.timetable.entity.*;
import com.university.timetable.repository.*;
import java.time.LocalTime;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;
    private final FacultyRepository facultyRepo;
    private final StudentRepository studentRepo;
    private final CourseRepository courseRepo;
    private final StudentSectionRepository sectionRepo;
    private final CourseRegistrationRepository regRepo;
    private final ClassroomRepository roomRepo;
    private final TimeSlotRepository slotRepo;
    private final FacultyAvailabilityRepository availRepo;
    private final NotificationRepository notifRepo;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepo,
            DepartmentRepository deptRepo,
            FacultyRepository facultyRepo,
            StudentRepository studentRepo,
            CourseRepository courseRepo,
            StudentSectionRepository sectionRepo,
            CourseRegistrationRepository regRepo,
            ClassroomRepository roomRepo,
            TimeSlotRepository slotRepo,
            FacultyAvailabilityRepository availRepo,
            NotificationRepository notifRepo,
            PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.deptRepo = deptRepo;
        this.facultyRepo = facultyRepo;
        this.studentRepo = studentRepo;
        this.courseRepo = courseRepo;
        this.sectionRepo = sectionRepo;
        this.regRepo = regRepo;
        this.roomRepo = roomRepo;
        this.slotRepo = slotRepo;
        this.availRepo = availRepo;
        this.notifRepo = notifRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepo.count() > 0) {
            return;
        }

        String defaultHash = passwordEncoder.encode("Password@123");

        Department cse = saveDept("CSE", "Computer Science & Engineering", "Turing Block");
        Department math = saveDept("MATH", "Applied Mathematics", "Euler Hall");
        Department ece = saveDept("ECE", "Electronics & Communication", "Maxwell Wing");

        saveUser("admin", "admin@univ.edu", "Dr. Arvind Mehta (Dean Academics)", Role.ADMIN, defaultHash);

        Faculty f1 = saveFaculty("prof.sharma", "sharma@univ.edu", "Dr. Priya Sharma", cse, "FAC-101", "Professor", 12, "Artificial Intelligence & Optimization", defaultHash);
        Faculty f2 = saveFaculty("prof.nair", "nair@univ.edu", "Prof. Karthik Nair", cse, "FAC-102", "Associate Professor", 12, "Data Structures & Algorithms", defaultHash);
        Faculty f3 = saveFaculty("prof.verma", "verma@univ.edu", "Dr. Sneha Verma", math, "FAC-201", "Associate Professor", 12, "Discrete Mathematics & Linear Algebra", defaultHash);
        Faculty f4 = saveFaculty("prof.iyer", "iyer@univ.edu", "Dr. Vikram Iyer", cse, "FAC-103", "Assistant Professor", 14, "Database Systems & Cloud Computing", defaultHash);
        Faculty f5 = saveFaculty("prof.kapoor", "kapoor@univ.edu", "Prof. Neha Kapoor", ece, "FAC-301", "Assistant Professor", 12, "Computer Networks & Embedded Systems", defaultHash);

        Student s1  = saveStudent("stu.aarav", "aarav@student.edu", "Aarav Patel", cse, "2024CSE001", "CS101,MA101", defaultHash);
        Student s2  = saveStudent("stu.diya", "diya@student.edu", "Diya Menon", cse, "2024CSE002", "CS101,MA101", defaultHash);
        Student s3  = saveStudent("stu.rohan", "rohan@student.edu", "Rohan Gupta", cse, "2024CSE003", "CS101,MA101", defaultHash);
        Student s4  = saveStudent("stu.ananya", "ananya@student.edu", "Ananya Krishnan", cse, "2024CSE004", "CS101,MA101", defaultHash);
        Student s5  = saveStudent("stu.kabir", "kabir@student.edu", "Kabir Joshi", cse, "2024CSE005", "CS101,MA101", defaultHash);
        Student s6  = saveStudent("stu.meera", "meera@student.edu", "Meera Deshmukh", cse, "2024CSE006", "CS101,MA101", defaultHash);
        Student s7  = saveStudent("stu.siddharth", "siddharth@student.edu", "Siddharth Rao", cse, "2024CSE007", "CS101,MA101", defaultHash);
        Student s8  = saveStudent("stu.tanya", "tanya@student.edu", "Tanya Singh", cse, "2024CSE008", "CS101,MA101", defaultHash);
        Student s9  = saveStudent("stu.varun", "varun@student.edu", "Varun Reddy", ece, "2024ECE001", "CS101,MA101", defaultHash);
        Student s10 = saveStudent("stu.isha", "isha@student.edu", "Isha Chatterjee", ece, "2024ECE002", "CS101,MA101", defaultHash);
        Student s11 = saveStudent("stu.aditya", "aditya@student.edu", "Aditya Malhotra", cse, "2024CSE009", "CS101,MA101", defaultHash);
        Student s12 = saveStudent("stu.kavya", "kavya@student.edu", "Kavya Subramanian", cse, "2024CSE010", "MA101", defaultHash);

        Course cs101 = saveCourse(cse, "CS101", "Programming Fundamentals", 4, 2, 1, 12, "LECTURE", null, f2, "#6366F1");
        Course cs301 = saveCourse(cse, "CS301", "Artificial Intelligence", 4, 3, 1, 6, "LECTURE", cs101, f1, "#2563EB");
        Course cs302 = saveCourse(cse, "CS302", "Database Management Systems", 4, 3, 1, 6, "LECTURE", cs101, f4, "#059669");
        Course ma201 = saveCourse(math, "MA201", "Discrete Mathematics & Logic", 3, 3, 1, 8, "LECTURE", null, f3, "#D97706");
        Course cs305 = saveCourse(cse, "CS305", "Algorithms & Complexity", 4, 3, 1, 8, "LECTURE", cs101, f2, "#7C3AED");
        Course cs310 = saveCourse(cse, "CS310", "AI & ML Systems Lab", 2, 2, 2, 6, "LAB", cs101, f1, "#DB2777");
        Course ec301 = saveCourse(ece, "EC301", "Computer Networks & Security", 3, 2, 1, 8, "ELECTIVE", null, f5, "#0891B2");

        saveSection(cs301, "CS301-A", f1, 6);
        saveSection(cs301, "CS301-B", f1, 6);
        saveSection(cs302, "CS302-A", f4, 6);
        saveSection(cs302, "CS302-B", f4, 6);
        saveSection(ma201, "MA201-A", f3, 8);
        saveSection(ma201, "MA201-B", f3, 8);
        saveSection(cs305, "CS305-A", f2, 8);
        saveSection(cs310, "CS310-L1", f1, 6);
        saveSection(cs310, "CS310-L2", f4, 6);
        saveSection(ec301, "EC301-A", f5, 8);

        for (Student s : List.of(s1, s2, s3)) {
            for (Course c : List.of(cs301, cs302, ma201, cs305, cs310)) saveReg(s, c);
        }
        for (Student s : List.of(s4, s5)) {
            for (Course c : List.of(cs301, cs302, ma201, cs305, ec301)) saveReg(s, c);
        }
        for (Course c : List.of(cs301, cs302, ma201, cs310, ec301)) saveReg(s6, c);
        for (Course c : List.of(cs301, cs302, ma201, cs310)) saveReg(s7, c);
        for (Course c : List.of(cs301, cs302, cs305, cs310)) saveReg(s8, c);
        for (Course c : List.of(cs301, ma201, ec301)) saveReg(s9, c);
        for (Course c : List.of(cs302, ma201, ec301)) saveReg(s10, c);
        for (Course c : List.of(cs301, cs302, cs305, cs310)) saveReg(s11, c);
        for (Course c : List.of(ma201, ec301)) saveReg(s12, c);

        saveRoom("TB-101", "Turing Block", 12, "LECTURE_HALL", "Smart Board, Projector, Audio");
        saveRoom("TB-102", "Turing Block", 10, "LECTURE_HALL", "Projector, Whiteboard");
        saveRoom("EH-201", "Euler Hall", 12, "LECTURE_HALL", "Dual Whiteboard, Projector");
        saveRoom("LAB-01", "Turing Block", 8, "LAB", "30 Workstations, GPU Cluster");
        saveRoom("MW-105", "Maxwell Wing", 10, "SEMINAR", "Conference Audio, Projector");

        String[] days = {"MON", "TUE", "WED", "THU", "FRI"};
        int[][] hours = {{9, 10}, {10, 11}, {11, 12}, {13, 14}, {14, 15}, {15, 16}};
        for (String day : days) {
            for (int i = 0; i < hours.length; i++) {
                TimeSlot ts = new TimeSlot();
                ts.setDayOfWeek(day);
                ts.setSlotIndex(i + 1);
                ts.setStartTime(LocalTime.of(hours[i][0], 0));
                ts.setEndTime(LocalTime.of(hours[i][1], 0));
                ts.setLabel(String.format("%s %02d:00 - %02d:00", day, hours[i][0], hours[i][1]));
                ts.setIsBreak(false);
                slotRepo.save(ts);
            }
        }

        List<TimeSlot> allSlots = slotRepo.findAllByOrderByDayOfWeekAscSlotIndexAsc();
        if (allSlots.size() >= 30) {
            saveAvail(f1, allSlots.get(0), "PREFERRED", "Prefers morning AI lectures");
            saveAvail(f1, allSlots.get(1), "PREFERRED", "Prefers morning AI lectures");
            saveAvail(f1, allSlots.get(5), "UNAVAILABLE", "Department committee");
            saveAvail(f1, allSlots.get(11), "UNAVAILABLE", "PhD advising");
            saveAvail(f2, allSlots.get(6), "PREFERRED", "Algorithms morning");
            saveAvail(f2, allSlots.get(7), "PREFERRED", "Algorithms morning");
            saveAvail(f2, allSlots.get(29), "UNAVAILABLE", "External seminar");
            saveAvail(f3, allSlots.get(2), "PREFERRED", "Discrete Math");
            saveAvail(f3, allSlots.get(8), "PREFERRED", "Discrete Math");
            saveAvail(f3, allSlots.get(18), "UNAVAILABLE", "Senate meeting");
            saveAvail(f4, allSlots.get(3), "PREFERRED", "Afternoon DBMS");
            saveAvail(f4, allSlots.get(9), "PREFERRED", "Afternoon DBMS");
            saveAvail(f4, allSlots.get(0), "UNAVAILABLE", "Lab maintenance");
            saveAvail(f5, allSlots.get(12), "PREFERRED", "Networks morning");
            saveAvail(f5, allSlots.get(24), "PREFERRED", "Networks Friday morning");
        }

        Notification n = new Notification();
        n.setTargetRole("ALL");
        n.setTitle("Fall-2026 Academic Setup Ready");
        n.setMessage("Sample university dataset loaded. Admin can run AI Timetable Generation & Sectioning.");
        notifRepo.save(n);
    }

    private Department saveDept(String code, String name, String building) {
        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setBuilding(building);
        return deptRepo.save(d);
    }

    private User saveUser(String username, String email, String fullName, Role role, String hash) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setFullName(fullName);
        u.setRole(role);
        u.setPasswordHash(hash);
        u.setActive(true);
        return userRepo.save(u);
    }

    private Faculty saveFaculty(String uName, String email, String fullName, Department d, String code, String desig, int maxH, String spec, String hash) {
        User u = saveUser(uName, email, fullName, Role.FACULTY, hash);
        Faculty f = new Faculty();
        f.setUser(u);
        f.setDepartment(d);
        f.setEmployeeCode(code);
        f.setDesignation(desig);
        f.setMaxWeeklyHours(maxH);
        f.setSpecialization(spec);
        return facultyRepo.save(f);
    }

    private Student saveStudent(String uName, String email, String fullName, Department d, String roll, String completed, String hash) {
        User u = saveUser(uName, email, fullName, Role.STUDENT, hash);
        Student s = new Student();
        s.setUser(u);
        s.setDepartment(d);
        s.setRollNumber(roll);
        s.setSemester(5);
        s.setBatchYear(2024);
        s.setCompletedCourseCodes(completed);
        return studentRepo.save(s);
    }

    private Course saveCourse(Department d, String code, String name, int credits, int hrs, int dur, int cap, String type, Course prereq, Faculty fac, String color) {
        Course c = new Course();
        c.setDepartment(d);
        c.setCode(code);
        c.setName(name);
        c.setCredits(credits);
        c.setWeeklyHours(hrs);
        c.setSessionDurationSlots(dur);
        c.setMaxSectionCapacity(cap);
        c.setCourseType(type);
        c.setPrerequisiteCourse(prereq);
        c.setAssignedFaculty(fac);
        c.setColorHex(color);
        return courseRepo.save(c);
    }

    private void saveSection(Course c, String code, Faculty f, int cap) {
        StudentSection sec = new StudentSection();
        sec.setCourse(c);
        sec.setSectionCode(code);
        sec.setFaculty(f);
        sec.setMaxCapacity(cap);
        sec.setEnrolledCount(0);
        sectionRepo.save(sec);
    }

    private void saveReg(Student s, Course c) {
        CourseRegistration r = new CourseRegistration();
        r.setStudent(s);
        r.setCourse(c);
        r.setSemester("Fall-2026");
        r.setRegistrationStatus("REGISTERED");
        regRepo.save(r);
    }

    private void saveRoom(String code, String bldg, int cap, String type, String equip) {
        Classroom cr = new Classroom();
        cr.setRoomCode(code);
        cr.setBuilding(bldg);
        cr.setCapacity(cap);
        cr.setRoomType(type);
        cr.setIsAvailable(true);
        cr.setEquipment(equip);
        roomRepo.save(cr);
    }

    private void saveAvail(Faculty f, TimeSlot ts, String status, String notes) {
        FacultyAvailability fa = new FacultyAvailability();
        fa.setFaculty(f);
        fa.setTimeSlot(ts);
        fa.setAvailabilityStatus(status);
        fa.setNotes(notes);
        availRepo.save(fa);
    }
}
