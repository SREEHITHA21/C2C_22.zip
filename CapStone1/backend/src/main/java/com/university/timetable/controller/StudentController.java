package com.university.timetable.controller;

import com.university.timetable.dto.AiDtos.AllocationDto;
import com.university.timetable.dto.AiDtos.StudentSectionDto;
import com.university.timetable.entity.*;
import com.university.timetable.repository.*;
import com.university.timetable.service.TimetableOptimizationService;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentRepository studentRepo;
    private final CourseRegistrationRepository regRepo;
    private final TimetableRepository timetableRepo;
    private final TimetableAllocationRepository allocRepo;
    private final TimetableStudentSectionRepository ttSecRepo;
    private final TimeSlotRepository slotRepo;
    private final NotificationRepository notifRepo;
    private final TimetableOptimizationService optimizationService;

    public StudentController(
            StudentRepository studentRepo,
            CourseRegistrationRepository regRepo,
            TimetableRepository timetableRepo,
            TimetableAllocationRepository allocRepo,
            TimetableStudentSectionRepository ttSecRepo,
            TimeSlotRepository slotRepo,
            NotificationRepository notifRepo,
            TimetableOptimizationService optimizationService) {
        this.studentRepo = studentRepo;
        this.regRepo = regRepo;
        this.timetableRepo = timetableRepo;
        this.allocRepo = allocRepo;
        this.ttSecRepo = ttSecRepo;
        this.slotRepo = slotRepo;
        this.notifRepo = notifRepo;
        this.optimizationService = optimizationService;
    }

    @GetMapping("/me")
    public Map<String, Object> myDashboard(Authentication auth) {
        Student student = studentRepo.findByUserUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));

        List<CourseRegistration> registrations = regRepo.findByStudentId(student.getId());
        Timetable published = timetableRepo.findTopByStatusOrderByPublishedAtDesc("PUBLISHED").orElse(null);

        List<StudentSectionDto> mySections = List.of();
        List<AllocationDto> mySchedule = List.of();
        if (published != null) {
            List<TimetableStudentSection> assigned = ttSecRepo.findByTimetableIdAndStudentId(published.getId(), student.getId());
            mySections = assigned.stream().map(optimizationService::toStudentSectionDto).toList();
            Set<Long> mySecIds = assigned.stream().map(a -> a.getSection().getId()).collect(Collectors.toSet());
            mySchedule = allocRepo.findByTimetableId(published.getId()).stream()
                    .filter(a -> mySecIds.contains(a.getSection().getId()))
                    .map(optimizationService::toAllocationDto)
                    .toList();
        }

        List<Notification> notifications = notifRepo.findByTargetRoleInOrderByCreatedAtDesc(List.of("ALL", "STUDENT"));
        List<TimeSlot> allSlots = slotRepo.findAllByOrderByDayOfWeekAscSlotIndexAsc();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("student", student);
        out.put("registrations", registrations);
        out.put("publishedTimetable", published);
        out.put("assignedSections", mySections);
        out.put("schedule", mySchedule);
        out.put("timeSlots", allSlots);
        out.put("notifications", notifications);
        return out;
    }

    @PutMapping("/notifications/{id}/read")
    public Notification markRead(@PathVariable Long id) {
        Notification n = notifRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        n.setIsRead(true);
        return notifRepo.save(n);
    }
}
