package com.university.timetable.controller;

import com.university.timetable.dto.AcademicDtos.*;
import com.university.timetable.dto.AiDtos.AllocationDto;
import com.university.timetable.entity.*;
import com.university.timetable.repository.*;
import com.university.timetable.service.TimetableOptimizationService;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/faculty")
public class FacultyController {

    private final FacultyRepository facultyRepo;
    private final CourseRepository courseRepo;
    private final StudentSectionRepository sectionRepo;
    private final TimeSlotRepository slotRepo;
    private final FacultyAvailabilityRepository availRepo;
    private final TimetableRepository timetableRepo;
    private final TimetableAllocationRepository allocRepo;
    private final NotificationRepository notifRepo;
    private final TimetableOptimizationService optimizationService;

    public FacultyController(
            FacultyRepository facultyRepo,
            CourseRepository courseRepo,
            StudentSectionRepository sectionRepo,
            TimeSlotRepository slotRepo,
            FacultyAvailabilityRepository availRepo,
            TimetableRepository timetableRepo,
            TimetableAllocationRepository allocRepo,
            NotificationRepository notifRepo,
            TimetableOptimizationService optimizationService) {
        this.facultyRepo = facultyRepo;
        this.courseRepo = courseRepo;
        this.sectionRepo = sectionRepo;
        this.slotRepo = slotRepo;
        this.availRepo = availRepo;
        this.timetableRepo = timetableRepo;
        this.allocRepo = allocRepo;
        this.notifRepo = notifRepo;
        this.optimizationService = optimizationService;
    }

    @GetMapping("/me")
    public Map<String, Object> myDashboard(Authentication auth) {
        Faculty faculty = facultyRepo.findByUserUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Faculty profile not found"));

        List<Course> assignedCourses = courseRepo.findAll().stream()
                .filter(c -> c.getAssignedFaculty() != null && c.getAssignedFaculty().getId().equals(faculty.getId()))
                .toList();

        List<StudentSection> sections = sectionRepo.findAll().stream()
                .filter(s -> s.getFaculty() != null && s.getFaculty().getId().equals(faculty.getId()))
                .toList();

        Timetable activeTt = timetableRepo.findTopByStatusOrderByPublishedAtDesc("PUBLISHED")
                .or(() -> timetableRepo.findAllByOrderByVersionNumberDescCreatedAtDesc().stream().findFirst())
                .orElse(null);

        List<AllocationDto> schedule = activeTt != null
                ? allocRepo.findByTimetableIdAndFacultyId(activeTt.getId(), faculty.getId())
                        .stream().map(optimizationService::toAllocationDto).toList()
                : List.of();

        List<FacultyAvailability> availability = availRepo.findByFacultyId(faculty.getId());
        List<TimeSlot> allSlots = slotRepo.findAllByOrderByDayOfWeekAscSlotIndexAsc();
        List<Notification> notifications = notifRepo.findByTargetRoleInOrderByCreatedAtDesc(List.of("ALL", "FACULTY"));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("faculty", faculty);
        out.put("assignedCourses", assignedCourses);
        out.put("assignedSections", sections);
        out.put("activeTimetable", activeTt);
        out.put("schedule", schedule);
        out.put("availability", availability);
        out.put("timeSlots", allSlots);
        out.put("notifications", notifications);
        return out;
    }

    @PutMapping("/me/availability")
    @Transactional
    public List<FacultyAvailability> updateAvailability(Authentication auth, @RequestBody UpdateAvailabilityReq req) {
        Faculty faculty = facultyRepo.findByUserUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Faculty profile not found"));

        for (AvailabilityItemReq item : req.items()) {
            TimeSlot ts = slotRepo.findById(item.timeSlotId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "TimeSlot not found"));
            FacultyAvailability fa = availRepo.findByFacultyIdAndTimeSlotId(faculty.getId(), ts.getId())
                    .orElseGet(FacultyAvailability::new);
            fa.setFaculty(faculty);
            fa.setTimeSlot(ts);
            fa.setAvailabilityStatus(item.availabilityStatus().toUpperCase());
            fa.setNotes(item.notes());
            availRepo.save(fa);
        }
        return availRepo.findByFacultyId(faculty.getId());
    }
}
