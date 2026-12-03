package com.university.timetable.service;

import com.university.timetable.dto.AcademicDtos.*;
import com.university.timetable.dto.AiDtos.*;
import com.university.timetable.entity.*;
import com.university.timetable.repository.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TimetableOptimizationService {

    private final FacultyRepository facultyRepo;
    private final StudentRepository studentRepo;
    private final CourseRepository courseRepo;
    private final StudentSectionRepository sectionRepo;
    private final CourseRegistrationRepository regRepo;
    private final ClassroomRepository roomRepo;
    private final TimeSlotRepository slotRepo;
    private final FacultyAvailabilityRepository availRepo;
    private final TimetableRepository timetableRepo;
    private final TimetableAllocationRepository allocRepo;
    private final TimetableStudentSectionRepository ttSecRepo;
    private final ConflictReportRepository conflictRepo;
    private final RepairHistoryRepository repairRepo;
    private final NotificationRepository notifRepo;
    private final RestClient restClient;

    public TimetableOptimizationService(
            FacultyRepository facultyRepo,
            StudentRepository studentRepo,
            CourseRepository courseRepo,
            StudentSectionRepository sectionRepo,
            CourseRegistrationRepository regRepo,
            ClassroomRepository roomRepo,
            TimeSlotRepository slotRepo,
            FacultyAvailabilityRepository availRepo,
            TimetableRepository timetableRepo,
            TimetableAllocationRepository allocRepo,
            TimetableStudentSectionRepository ttSecRepo,
            ConflictReportRepository conflictRepo,
            RepairHistoryRepository repairRepo,
            NotificationRepository notifRepo,
            @Value("${app.ai-service.url}") String aiServiceUrl) {
        this.facultyRepo = facultyRepo;
        this.studentRepo = studentRepo;
        this.courseRepo = courseRepo;
        this.sectionRepo = sectionRepo;
        this.regRepo = regRepo;
        this.roomRepo = roomRepo;
        this.slotRepo = slotRepo;
        this.availRepo = availRepo;
        this.timetableRepo = timetableRepo;
        this.allocRepo = allocRepo;
        this.ttSecRepo = ttSecRepo;
        this.conflictRepo = conflictRepo;
        this.repairRepo = repairRepo;
        this.notifRepo = notifRepo;
        this.restClient = RestClient.builder().baseUrl(aiServiceUrl).build();
    }

    public OptimizationRequest buildOptimizationRequest(String semester, int timeLimit, boolean minimizeChanges, Long baseTimetableId) {
        List<FacultyIn> facIn = facultyRepo.findAll().stream()
                .map(f -> new FacultyIn(f.getId(), f.getUser().getFullName(), f.getEmployeeCode(), f.getDepartment().getCode(), f.getMaxWeeklyHours()))
                .toList();

        List<StudentIn> stuIn = studentRepo.findAll().stream()
                .map(s -> new StudentIn(
                        s.getId(),
                        s.getUser().getFullName(),
                        s.getRollNumber(),
                        s.getCompletedCourseCodes() == null || s.getCompletedCourseCodes().isBlank()
                                ? List.of()
                                : Arrays.stream(s.getCompletedCourseCodes().split(","))
                                        .map(String::trim)
                                        .filter(str -> !str.isEmpty())
                                        .toList()))
                .toList();

        List<CourseIn> courseIn = courseRepo.findAll().stream()
                .map(c -> new CourseIn(
                        c.getId(),
                        c.getCode(),
                        c.getName(),
                        c.getWeeklyHours(),
                        c.getSessionDurationSlots(),
                        c.getMaxSectionCapacity(),
                        c.getCourseType(),
                        c.getPrerequisiteCourse() != null ? c.getPrerequisiteCourse().getId() : null,
                        c.getPrerequisiteCourse() != null ? c.getPrerequisiteCourse().getCode() : null,
                        c.getAssignedFaculty() != null ? c.getAssignedFaculty().getId() : null,
                        c.getColorHex()))
                .toList();

        List<SectionIn> secIn = sectionRepo.findAll().stream()
                .map(s -> new SectionIn(
                        s.getId(),
                        s.getCourse().getId(),
                        s.getSectionCode(),
                        s.getFaculty() != null ? s.getFaculty().getId() : null,
                        s.getMaxCapacity()))
                .toList();

        List<RegistrationIn> regIn = regRepo.findBySemester(semester).stream()
                .filter(r -> !"DROPPED".equalsIgnoreCase(r.getRegistrationStatus()))
                .map(r -> new RegistrationIn(r.getStudent().getId(), r.getCourse().getId()))
                .toList();

        List<ClassroomIn> roomIn = roomRepo.findAll().stream()
                .map(r -> new ClassroomIn(r.getId(), r.getRoomCode(), r.getBuilding(), r.getCapacity(), r.getRoomType(), r.getIsAvailable()))
                .toList();

        List<TimeSlotIn> slotIn = slotRepo.findAllByOrderByDayOfWeekAscSlotIndexAsc().stream()
                .map(ts -> new TimeSlotIn(ts.getId(), ts.getDayOfWeek(), ts.getSlotIndex(), ts.getStartTime().toString(), ts.getEndTime().toString(), ts.getLabel(), ts.getIsBreak()))
                .toList();

        List<FacultyAvailIn> availIn = availRepo.findAll().stream()
                .map(fa -> new FacultyAvailIn(fa.getFaculty().getId(), fa.getTimeSlot().getId(), fa.getAvailabilityStatus()))
                .toList();

        List<AllocationDto> existingAllocs = List.of();
        List<StudentSectionDto> existingSecs = List.of();
        if (baseTimetableId != null) {
            existingAllocs = allocRepo.findByTimetableId(baseTimetableId).stream().map(this::toAllocationDto).toList();
            existingSecs = ttSecRepo.findByTimetableId(baseTimetableId).stream().map(this::toStudentSectionDto).toList();
        }

        return new OptimizationRequest(
                semester, timeLimit, minimizeChanges,
                facIn, stuIn, courseIn, secIn, regIn, roomIn, slotIn, availIn,
                existingAllocs, existingSecs);
    }

    @Transactional
    public Map<String, Object> generateAndPersist(GenerateTimetableReq req, User creator) {
        String semester = req.semester() != null && !req.semester().isBlank() ? req.semester() : "Fall-2026";
        int timeLimit = req.timeLimitSeconds() != null ? req.timeLimitSeconds() : 15;
        boolean minChanges = req.minimizeChanges() == null || req.minimizeChanges();

        OptimizationRequest aiReq = buildOptimizationRequest(semester, timeLimit, minChanges, req.baseTimetableId());
        OptimizationResponse aiRes;
        try {
            aiRes = restClient.post()
                    .uri("/optimize")
                    .body(aiReq)
                    .retrieve()
                    .body(OptimizationResponse.class);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "AI Optimization Service unreachable at configured URL: " + ex.getMessage());
        }

        if (aiRes == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from AI Optimization Service");
        }

        int nextVersion = timetableRepo.findTopBySemesterOrderByVersionNumberDesc(semester)
                .map(t -> t.getVersionNumber() + 1)
                .orElse(1);

        Timetable tt = new Timetable();
        tt.setName(req.name() != null && !req.name().isBlank() ? req.name() : semester + " AI Schedule v" + nextVersion);
        tt.setSemester(semester);
        tt.setVersionNumber(nextVersion);
        tt.setStatus("INFEASIBLE".equals(aiRes.status()) ? "DRAFT" : "OPTIMIZED");
        if (req.baseTimetableId() != null) {
            timetableRepo.findById(req.baseTimetableId()).ifPresent(tt::setParentTimetable);
        }
        tt.setFitnessScore(aiRes.metrics().fitnessScore());
        tt.setHardViolations(aiRes.metrics().hardViolations());
        tt.setSoftPenalty(aiRes.metrics().softPenalty());
        tt.setSummary(aiRes.message());
        tt.setCreatedBy(creator);
        tt = timetableRepo.save(tt);

        persistSolutionEntities(tt, aiRes);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("timetable", tt);
        payload.put("aiResponse", aiRes);
        return payload;
    }

    @Transactional
    public Map<String, Object> simulateConflictAndRepair(SimulateConflictReq req, User actor) {
        Timetable base = req.timetableId() != null
                ? timetableRepo.findById(req.timetableId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Timetable not found"))
                : timetableRepo.findAllByOrderByVersionNumberDescCreatedAtDesc().stream().findFirst()
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Generate a timetable first before simulating a conflict"));

        OptimizationRequest problem = buildOptimizationRequest(base.getSemester(), 15, true, base.getId());
        List<AllocationDto> broken = new ArrayList<>(allocRepo.findByTimetableId(base.getId()).stream().map(this::toAllocationDto).toList());
        List<StudentSectionDto> brokenSecs = ttSecRepo.findByTimetableId(base.getId()).stream().map(this::toStudentSectionDto).toList();

        // Inject an explicit clash by moving a second section to collide with the first section's slot & room
        List<StudentSection> allSecs = sectionRepo.findAll();
        if (broken.size() >= 2) {
            AllocationDto anchor = req.sectionAId() != null
                    ? broken.stream().filter(a -> a.sectionId().equals(req.sectionAId())).findFirst().orElse(broken.get(0))
                    : broken.get(0);

            int targetIdx = -1;
            for (int i = 0; i < broken.size(); i++) {
                AllocationDto cand = broken.get(i);
                boolean matchesB = req.sectionBId() != null
                        ? cand.sectionId().equals(req.sectionBId())
                        : !cand.sectionId().equals(anchor.sectionId()) && !cand.courseId().equals(anchor.courseId());
                if (matchesB) {
                    targetIdx = i;
                    break;
                }
            }
            if (targetIdx >= 0) {
                AllocationDto target = broken.get(targetIdx);
                Long clashSlotId = req.timeSlotId() != null ? req.timeSlotId() : anchor.timeSlotId();
                Long clashRoomId = req.classroomId() != null ? req.classroomId() : anchor.classroomId();
                broken.set(targetIdx, new AllocationDto(
                        target.courseId(), target.courseCode(), target.courseName(),
                        target.sectionId(), target.sectionCode(), target.facultyId(), target.facultyName(),
                        clashRoomId, anchor.roomCode(), clashSlotId, anchor.slotLabel(),
                        anchor.dayOfWeek(), anchor.slotIndex(), target.durationSlots(),
                        false, target.colorHex(), "Injected conflict for XAI repair demonstration"));
            }
        } else if (allSecs.size() >= 2 && !problem.classrooms().isEmpty() && !problem.timeSlots().isEmpty()) {
            ClassroomIn r = problem.classrooms().get(0);
            TimeSlotIn ts = problem.timeSlots().get(0);
            for (int i = 0; i < 2; i++) {
                StudentSection s = allSecs.get(i);
                Long fid = s.getFaculty() != null ? s.getFaculty().getId() : s.getCourse().getAssignedFaculty().getId();
                broken.add(new AllocationDto(
                        s.getCourse().getId(), s.getCourse().getCode(), s.getCourse().getName(),
                        s.getId(), s.getSectionCode(), fid, "",
                        r.id(), r.roomCode(), ts.id(), ts.label(), ts.dayOfWeek(), ts.slotIndex(), 1,
                        false, s.getCourse().getColorHex(), "Injected clash"));
            }
        }

        OptimizationResponse aiRes;
        try {
            aiRes = restClient.post()
                    .uri("/repair")
                    .body(new RepairRequest(problem, broken, brokenSecs))
                    .retrieve()
                    .body(OptimizationResponse.class);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI Repair Service error: " + ex.getMessage());
        }

        if (aiRes == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from AI Repair Service");
        }

        int nextVersion = timetableRepo.findTopBySemesterOrderByVersionNumberDesc(base.getSemester())
                .map(t -> t.getVersionNumber() + 1)
                .orElse(1);

        Timetable repairedTt = new Timetable();
        repairedTt.setName(base.getSemester() + " Conflict-Repaired v" + nextVersion);
        repairedTt.setSemester(base.getSemester());
        repairedTt.setVersionNumber(nextVersion);
        repairedTt.setStatus("INFEASIBLE".equals(aiRes.status()) ? "DRAFT" : "OPTIMIZED");
        repairedTt.setParentTimetable(base);
        repairedTt.setFitnessScore(aiRes.metrics().fitnessScore());
        repairedTt.setHardViolations(aiRes.metrics().hardViolations());
        repairedTt.setSoftPenalty(aiRes.metrics().softPenalty());
        repairedTt.setSummary(aiRes.message());
        repairedTt.setCreatedBy(actor);
        repairedTt = timetableRepo.save(repairedTt);

        persistSolutionEntities(repairedTt, aiRes);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("timetable", repairedTt);
        payload.put("aiResponse", aiRes);
        return payload;
    }

    @Transactional
    public Timetable publishTimetable(Long timetableId) {
        Timetable tt = timetableRepo.findById(timetableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Timetable not found"));

        if (tt.getHardViolations() > 0 && allocRepo.findByTimetableId(timetableId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot publish an infeasible or empty timetable");
        }

        timetableRepo.findTopByStatusOrderByPublishedAtDesc("PUBLISHED").ifPresent(prev -> {
            if (!prev.getId().equals(tt.getId())) {
                prev.setStatus("ARCHIVED");
                timetableRepo.save(prev);
            }
        });

        tt.setStatus("PUBLISHED");
        tt.setPublishedAt(Instant.now());
        Timetable saved = timetableRepo.save(tt);

        // Sync course_registrations & section enrollment counts
        List<TimetableStudentSection> assignments = ttSecRepo.findByTimetableId(timetableId);
        Map<String, StudentSection> byStuCourse = new HashMap<>();
        Map<Long, Integer> secCounts = new HashMap<>();
        for (TimetableStudentSection a : assignments) {
            byStuCourse.put(a.getStudent().getId() + ":" + a.getCourse().getId(), a.getSection());
            secCounts.merge(a.getSection().getId(), 1, Integer::sum);
        }

        for (CourseRegistration reg : regRepo.findBySemester(tt.getSemester())) {
            StudentSection assigned = byStuCourse.get(reg.getStudent().getId() + ":" + reg.getCourse().getId());
            if (assigned != null) {
                reg.setAssignedSection(assigned);
                reg.setRegistrationStatus("SECTIONED");
                regRepo.save(reg);
            }
        }
        for (StudentSection sec : sectionRepo.findAll()) {
            sec.setEnrolledCount(secCounts.getOrDefault(sec.getId(), 0));
            sectionRepo.save(sec);
        }

        Notification stuNotif = new Notification();
        stuNotif.setTargetRole("STUDENT");
        stuNotif.setTimetable(saved);
        stuNotif.setTitle("Timetable Published: " + saved.getName());
        stuNotif.setMessage("Your clash-free weekly timetable and course sections for " + saved.getSemester() + " are now live.");
        notifRepo.save(stuNotif);

        Notification facNotif = new Notification();
        facNotif.setTargetRole("FACULTY");
        facNotif.setTimetable(saved);
        facNotif.setTitle("Teaching Schedule Published: " + saved.getName());
        facNotif.setMessage("Updated teaching schedule and classroom allocations for " + saved.getSemester() + " have been published.");
        notifRepo.save(facNotif);

        return saved;
    }

    private void persistSolutionEntities(Timetable tt, OptimizationResponse aiRes) {
        Map<Long, Course> courses = courseRepo.findAll().stream().collect(Collectors.toMap(Course::getId, c -> c));
        Map<Long, StudentSection> sections = sectionRepo.findAll().stream().collect(Collectors.toMap(StudentSection::getId, s -> s));
        Map<Long, Faculty> faculty = facultyRepo.findAll().stream().collect(Collectors.toMap(Faculty::getId, f -> f));
        Map<Long, Classroom> rooms = roomRepo.findAll().stream().collect(Collectors.toMap(Classroom::getId, r -> r));
        Map<Long, TimeSlot> slots = slotRepo.findAll().stream().collect(Collectors.toMap(TimeSlot::getId, ts -> ts));
        Map<Long, Student> students = studentRepo.findAll().stream().collect(Collectors.toMap(Student::getId, st -> st));

        if (aiRes.allocations() != null) {
            for (AllocationDto dto : aiRes.allocations()) {
                TimetableAllocation a = new TimetableAllocation();
                a.setTimetable(tt);
                a.setCourse(courses.get(dto.courseId()));
                a.setSection(sections.get(dto.sectionId()));
                a.setFaculty(faculty.get(dto.facultyId()));
                a.setClassroom(rooms.get(dto.classroomId()));
                a.setTimeSlot(slots.get(dto.timeSlotId()));
                a.setDurationSlots(dto.durationSlots() != null ? dto.durationSlots() : 1);
                a.setIsRepaired(Boolean.TRUE.equals(dto.isRepaired()));
                a.setColorHex(dto.colorHex() != null ? dto.colorHex() : "#3B82F6");
                a.setNotes(dto.notes());
                allocRepo.save(a);
            }
        }

        if (aiRes.studentSectionAssignments() != null) {
            for (StudentSectionDto dto : aiRes.studentSectionAssignments()) {
                TimetableStudentSection tss = new TimetableStudentSection();
                tss.setTimetable(tt);
                tss.setStudent(students.get(dto.studentId()));
                tss.setCourse(courses.get(dto.courseId()));
                tss.setSection(sections.get(dto.sectionId()));
                ttSecRepo.save(tss);
            }
        }

        List<ConflictReport> savedReports = new ArrayList<>();
        if (aiRes.detectedConflicts() != null) {
            for (ConflictReportDto c : aiRes.detectedConflicts()) {
                savedReports.add(saveConflict(tt, c));
            }
        }
        if (aiRes.unresolvedConflicts() != null) {
            for (ConflictReportDto c : aiRes.unresolvedConflicts()) {
                saveConflict(tt, c);
            }
        }

        if (aiRes.repairHistory() != null) {
            for (int i = 0; i < aiRes.repairHistory().size(); i++) {
                RepairHistoryDto r = aiRes.repairHistory().get(i);
                RepairHistory rh = new RepairHistory();
                rh.setTimetable(tt);
                if (i < savedReports.size()) {
                    rh.setConflictReport(savedReports.get(i));
                }
                rh.setRepairAction(r.repairAction());
                rh.setOriginalAllocationSummary(r.originalAllocationSummary());
                rh.setRepairedAllocationSummary(r.repairedAllocationSummary());
                rh.setExplanation(r.explanation());
                rh.setReason(r.reason());
                rh.setDeltaCost(r.deltaCost() != null ? r.deltaCost() : 0);
                rh.setAppliedAutomatically(r.appliedAutomatically() == null || r.appliedAutomatically());
                repairRepo.save(rh);
            }
        }

        if (aiRes.sectionEnrollmentCounts() != null) {
            for (StudentSection sec : sections.values()) {
                sec.setEnrolledCount(aiRes.sectionEnrollmentCounts().getOrDefault(sec.getId(), 0));
                sectionRepo.save(sec);
            }
        }
    }

    private ConflictReport saveConflict(Timetable tt, ConflictReportDto c) {
        ConflictReport cr = new ConflictReport();
        cr.setTimetable(tt);
        cr.setConflictType(c.conflictType());
        cr.setSeverity(c.severity() != null ? c.severity() : "HARD");
        cr.setEntityDescription(c.entityDescription());
        cr.setAffectedStudents(c.affectedStudents());
        cr.setAffectedFaculty(c.affectedFaculty());
        cr.setAffectedCourses(c.affectedCourses());
        cr.setAffectedClassroom(c.affectedClassroom());
        cr.setTimeSlotLabel(c.timeSlotLabel());
        cr.setExplanation(c.explanation());
        cr.setStatus(c.status() != null ? c.status() : "DETECTED");
        return conflictRepo.save(cr);
    }

    public AllocationDto toAllocationDto(TimetableAllocation a) {
        return new AllocationDto(
                a.getCourse().getId(),
                a.getCourse().getCode(),
                a.getCourse().getName(),
                a.getSection().getId(),
                a.getSection().getSectionCode(),
                a.getFaculty().getId(),
                a.getFaculty().getUser().getFullName(),
                a.getClassroom().getId(),
                a.getClassroom().getRoomCode(),
                a.getTimeSlot().getId(),
                a.getTimeSlot().getLabel(),
                a.getTimeSlot().getDayOfWeek(),
                a.getTimeSlot().getSlotIndex(),
                a.getDurationSlots(),
                a.getIsRepaired(),
                a.getColorHex(),
                a.getNotes());
    }

    public StudentSectionDto toStudentSectionDto(TimetableStudentSection tss) {
        return new StudentSectionDto(
                tss.getStudent().getId(),
                tss.getStudent().getUser().getFullName(),
                tss.getStudent().getRollNumber(),
                tss.getCourse().getId(),
                tss.getCourse().getCode(),
                tss.getSection().getId(),
                tss.getSection().getSectionCode());
    }
}
