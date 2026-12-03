package com.university.timetable.controller;

import com.university.timetable.dto.AcademicDtos.*;
import com.university.timetable.entity.*;
import com.university.timetable.repository.*;
import java.time.LocalTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final DepartmentRepository deptRepo;
    private final FacultyRepository facultyRepo;
    private final StudentRepository studentRepo;
    private final CourseRepository courseRepo;
    private final StudentSectionRepository sectionRepo;
    private final ClassroomRepository roomRepo;
    private final TimeSlotRepository slotRepo;
    private final CourseRegistrationRepository regRepo;
    private final UserRepository userRepo;
    private final TimetableRepository timetableRepo;
    private final TimetableAllocationRepository allocRepo;
    private final ConflictReportRepository conflictRepo;
    private final RepairHistoryRepository repairRepo;
    private final NotificationRepository notifRepo;
    private final PasswordEncoder passwordEncoder;

    public AdminController(
            DepartmentRepository deptRepo,
            FacultyRepository facultyRepo,
            StudentRepository studentRepo,
            CourseRepository courseRepo,
            StudentSectionRepository sectionRepo,
            ClassroomRepository roomRepo,
            TimeSlotRepository slotRepo,
            CourseRegistrationRepository regRepo,
            UserRepository userRepo,
            TimetableRepository timetableRepo,
            TimetableAllocationRepository allocRepo,
            ConflictReportRepository conflictRepo,
            RepairHistoryRepository repairRepo,
            NotificationRepository notifRepo,
            PasswordEncoder passwordEncoder) {
        this.deptRepo = deptRepo;
        this.facultyRepo = facultyRepo;
        this.studentRepo = studentRepo;
        this.courseRepo = courseRepo;
        this.sectionRepo = sectionRepo;
        this.roomRepo = roomRepo;
        this.slotRepo = slotRepo;
        this.regRepo = regRepo;
        this.userRepo = userRepo;
        this.timetableRepo = timetableRepo;
        this.allocRepo = allocRepo;
        this.conflictRepo = conflictRepo;
        this.repairRepo = repairRepo;
        this.notifRepo = notifRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        List<Timetable> versions = timetableRepo.findAllByOrderByVersionNumberDescCreatedAtDesc();
        Timetable latest = versions.isEmpty() ? null : versions.get(0);
        long totalConflicts = latest != null ? conflictRepo.findByTimetableId(latest.getId()).size() : 0;
        long repairedCount = latest != null
                ? conflictRepo.findByTimetableId(latest.getId()).stream().filter(c -> "REPAIRED".equals(c.getStatus())).count()
                : 0;
        long unresolvedCount = latest != null
                ? conflictRepo.findByTimetableId(latest.getId()).stream().filter(c -> "UNRESOLVED".equals(c.getStatus())).count()
                : 0;

        // Faculty workload distribution for Chart.js
        Map<String, Integer> facultyLoad = new LinkedHashMap<>();
        if (latest != null) {
            for (TimetableAllocation a : allocRepo.findByTimetableId(latest.getId())) {
                facultyLoad.merge(a.getFaculty().getUser().getFullName(), a.getDurationSlots(), Integer::sum);
            }
        }
        // Room utilization counts
        Map<String, Integer> roomUsage = new LinkedHashMap<>();
        if (latest != null) {
            for (TimetableAllocation a : allocRepo.findByTimetableId(latest.getId())) {
                roomUsage.merge(a.getClassroom().getRoomCode(), a.getDurationSlots(), Integer::sum);
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalStudents", studentRepo.count());
        out.put("totalFaculty", facultyRepo.count());
        out.put("totalCourses", courseRepo.count());
        out.put("totalSections", sectionRepo.count());
        out.put("totalClassrooms", roomRepo.count());
        out.put("totalRegistrations", regRepo.count());
        out.put("totalConflicts", totalConflicts);
        out.put("repairedConflicts", repairedCount);
        out.put("unresolvedConflicts", unresolvedCount);
        out.put("latestTimetable", latest);
        out.put("facultyWorkloadChart", facultyLoad);
        out.put("roomUsageChart", roomUsage);
        out.put("totalRepairsLogged", repairRepo.count());
        return out;
    }

    // Departments
    @GetMapping("/departments")
    public List<Department> getDepartments() { return deptRepo.findAll(); }

    @PostMapping("/departments")
    public Department createDepartment(@RequestBody CreateDepartmentReq req) {
        Department d = new Department();
        d.setCode(req.code());
        d.setName(req.name());
        d.setBuilding(req.building());
        return deptRepo.save(d);
    }

    @DeleteMapping("/departments/{id}")
    public void deleteDepartment(@PathVariable Long id) { deptRepo.deleteById(id); }

    // Faculty
    @GetMapping("/faculty")
    public List<Faculty> getFaculty() { return facultyRepo.findAll(); }

    @PostMapping("/faculty")
    public Faculty createFaculty(@RequestBody CreateFacultyReq req) {
        if (userRepo.existsByUsername(req.username()) || userRepo.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email already exists");
        }
        Department dept = deptRepo.findById(req.departmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        User u = new User();
        u.setUsername(req.username());
        u.setEmail(req.email());
        u.setFullName(req.fullName());
        u.setRole(Role.FACULTY);
        u.setPasswordHash(passwordEncoder.encode(req.password() != null && !req.password().isBlank() ? req.password() : "Password@123"));
        u = userRepo.save(u);

        Faculty f = new Faculty();
        f.setUser(u);
        f.setDepartment(dept);
        f.setEmployeeCode(req.employeeCode());
        f.setDesignation(req.designation() != null ? req.designation() : "Assistant Professor");
        f.setMaxWeeklyHours(req.maxWeeklyHours() != null ? req.maxWeeklyHours() : 14);
        f.setSpecialization(req.specialization());
        return facultyRepo.save(f);
    }

    @DeleteMapping("/faculty/{id}")
    public void deleteFaculty(@PathVariable Long id) { facultyRepo.deleteById(id); }

    // Students
    @GetMapping("/students")
    public List<Student> getStudents() { return studentRepo.findAll(); }

    @PostMapping("/students")
    public Student createStudent(@RequestBody CreateStudentReq req) {
        if (userRepo.existsByUsername(req.username()) || userRepo.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email already exists");
        }
        Department dept = deptRepo.findById(req.departmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        User u = new User();
        u.setUsername(req.username());
        u.setEmail(req.email());
        u.setFullName(req.fullName());
        u.setRole(Role.STUDENT);
        u.setPasswordHash(passwordEncoder.encode(req.password() != null && !req.password().isBlank() ? req.password() : "Password@123"));
        u = userRepo.save(u);

        Student s = new Student();
        s.setUser(u);
        s.setDepartment(dept);
        s.setRollNumber(req.rollNumber());
        s.setSemester(req.semester() != null ? req.semester() : 5);
        s.setBatchYear(req.batchYear() != null ? req.batchYear() : 2024);
        s.setCompletedCourseCodes(req.completedCourseCodes() != null ? req.completedCourseCodes() : "");
        return studentRepo.save(s);
    }

    @DeleteMapping("/students/{id}")
    public void deleteStudent(@PathVariable Long id) { studentRepo.deleteById(id); }

    // Courses
    @GetMapping("/courses")
    public List<Course> getCourses() { return courseRepo.findAll(); }

    @PostMapping("/courses")
    public Course createCourse(@RequestBody CreateCourseReq req) {
        Department dept = deptRepo.findById(req.departmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        Course c = new Course();
        c.setDepartment(dept);
        c.setCode(req.code());
        c.setName(req.name());
        c.setCredits(req.credits() != null ? req.credits() : 3);
        c.setWeeklyHours(req.weeklyHours() != null ? req.weeklyHours() : 3);
        c.setSessionDurationSlots(req.sessionDurationSlots() != null ? req.sessionDurationSlots() : 1);
        c.setMaxSectionCapacity(req.maxSectionCapacity() != null ? req.maxSectionCapacity() : 40);
        c.setCourseType(req.courseType() != null ? req.courseType() : "LECTURE");
        if (req.prerequisiteCourseId() != null) {
            courseRepo.findById(req.prerequisiteCourseId()).ifPresent(c::setPrerequisiteCourse);
        }
        if (req.assignedFacultyId() != null) {
            facultyRepo.findById(req.assignedFacultyId()).ifPresent(c::setAssignedFaculty);
        }
        c.setColorHex(req.colorHex() != null && !req.colorHex().isBlank() ? req.colorHex() : "#3B82F6");
        return courseRepo.save(c);
    }

    @PostMapping("/courses/{courseId}/assign-faculty/{facultyId}")
    public Course assignFaculty(@PathVariable Long courseId, @PathVariable Long facultyId) {
        Course c = courseRepo.findById(courseId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
        Faculty f = facultyRepo.findById(facultyId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Faculty not found"));
        c.setAssignedFaculty(f);
        return courseRepo.save(c);
    }

    @DeleteMapping("/courses/{id}")
    public void deleteCourse(@PathVariable Long id) { courseRepo.deleteById(id); }

    // Sections
    @GetMapping("/sections")
    public List<StudentSection> getSections() { return sectionRepo.findAll(); }

    @PostMapping("/sections")
    public StudentSection createSection(@RequestBody CreateSectionReq req) {
        Course c = courseRepo.findById(req.courseId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
        StudentSection sec = new StudentSection();
        sec.setCourse(c);
        sec.setSectionCode(req.sectionCode());
        if (req.facultyId() != null) {
            facultyRepo.findById(req.facultyId()).ifPresent(sec::setFaculty);
        } else {
            sec.setFaculty(c.getAssignedFaculty());
        }
        sec.setMaxCapacity(req.maxCapacity() != null ? req.maxCapacity() : c.getMaxSectionCapacity());
        return sectionRepo.save(sec);
    }

    @DeleteMapping("/sections/{id}")
    public void deleteSection(@PathVariable Long id) { sectionRepo.deleteById(id); }

    // Classrooms
    @GetMapping("/classrooms")
    public List<Classroom> getClassrooms() { return roomRepo.findAll(); }

    @PostMapping("/classrooms")
    public Classroom createClassroom(@RequestBody CreateClassroomReq req) {
        Classroom cr = new Classroom();
        cr.setRoomCode(req.roomCode());
        cr.setBuilding(req.building());
        cr.setCapacity(req.capacity());
        cr.setRoomType(req.roomType() != null ? req.roomType() : "LECTURE_HALL");
        cr.setIsAvailable(req.isAvailable() == null || req.isAvailable());
        cr.setEquipment(req.equipment() != null ? req.equipment() : "Projector, Whiteboard");
        return roomRepo.save(cr);
    }

    @PutMapping("/classrooms/{id}/toggle-availability")
    public Classroom toggleRoom(@PathVariable Long id) {
        Classroom cr = roomRepo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Classroom not found"));
        cr.setIsAvailable(!Boolean.TRUE.equals(cr.getIsAvailable()));
        return roomRepo.save(cr);
    }

    @DeleteMapping("/classrooms/{id}")
    public void deleteClassroom(@PathVariable Long id) { roomRepo.deleteById(id); }

    // Time Slots
    @GetMapping("/time-slots")
    public List<TimeSlot> getTimeSlots() { return slotRepo.findAllByOrderByDayOfWeekAscSlotIndexAsc(); }

    @PostMapping("/time-slots")
    public TimeSlot createTimeSlot(@RequestBody CreateTimeSlotReq req) {
        TimeSlot ts = new TimeSlot();
        ts.setDayOfWeek(req.dayOfWeek().toUpperCase());
        ts.setSlotIndex(req.slotIndex());
        ts.setStartTime(LocalTime.parse(req.startTime()));
        ts.setEndTime(LocalTime.parse(req.endTime()));
        ts.setLabel(req.label() != null && !req.label().isBlank()
                ? req.label()
                : req.dayOfWeek().toUpperCase() + " " + req.startTime() + " - " + req.endTime());
        ts.setIsBreak(Boolean.TRUE.equals(req.isBreak()));
        return slotRepo.save(ts);
    }

    @DeleteMapping("/time-slots/{id}")
    public void deleteTimeSlot(@PathVariable Long id) { slotRepo.deleteById(id); }

    // Course Registrations
    @GetMapping("/registrations")
    public List<CourseRegistration> getRegistrations() { return regRepo.findAll(); }

    @PostMapping("/registrations")
    public CourseRegistration createRegistration(@RequestBody CreateRegistrationReq req) {
        Student s = studentRepo.findById(req.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        Course c = courseRepo.findById(req.courseId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
        CourseRegistration r = new CourseRegistration();
        r.setStudent(s);
        r.setCourse(c);
        r.setSemester(req.semester() != null ? req.semester() : "Fall-2026");
        r.setRegistrationStatus("REGISTERED");
        return regRepo.save(r);
    }

    @DeleteMapping("/registrations/{id}")
    public void deleteRegistration(@PathVariable Long id) { regRepo.deleteById(id); }

    @GetMapping("/notifications")
    public List<Notification> getNotifications() {
        return notifRepo.findByTargetRoleInOrderByCreatedAtDesc(List.of("ALL", "ADMIN"));
    }
}
