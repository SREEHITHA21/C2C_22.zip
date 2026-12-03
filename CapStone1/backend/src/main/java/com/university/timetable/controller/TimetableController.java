package com.university.timetable.controller;

import com.university.timetable.dto.AcademicDtos.*;
import com.university.timetable.entity.*;
import com.university.timetable.repository.*;
import com.university.timetable.service.TimetableOptimizationService;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/timetables")
public class TimetableController {

    private final TimetableRepository timetableRepo;
    private final TimetableAllocationRepository allocRepo;
    private final TimetableStudentSectionRepository ttSecRepo;
    private final ConflictReportRepository conflictRepo;
    private final RepairHistoryRepository repairRepo;
    private final TimeSlotRepository slotRepo;
    private final UserRepository userRepo;
    private final TimetableOptimizationService optimizationService;

    public TimetableController(
            TimetableRepository timetableRepo,
            TimetableAllocationRepository allocRepo,
            TimetableStudentSectionRepository ttSecRepo,
            ConflictReportRepository conflictRepo,
            RepairHistoryRepository repairRepo,
            TimeSlotRepository slotRepo,
            UserRepository userRepo,
            TimetableOptimizationService optimizationService) {
        this.timetableRepo = timetableRepo;
        this.allocRepo = allocRepo;
        this.ttSecRepo = ttSecRepo;
        this.conflictRepo = conflictRepo;
        this.repairRepo = repairRepo;
        this.slotRepo = slotRepo;
        this.userRepo = userRepo;
        this.optimizationService = optimizationService;
    }

    @GetMapping
    public List<Timetable> listAll() {
        return timetableRepo.findAllByOrderByVersionNumberDescCreatedAtDesc();
    }

    @GetMapping("/published")
    public Map<String, Object> getPublished() {
        Timetable tt = timetableRepo.findTopByStatusOrderByPublishedAtDesc("PUBLISHED")
                .orElse(null);
        if (tt == null) {
            return Map.of("published", false, "timeSlots", slotRepo.findAllByOrderByDayOfWeekAscSlotIndexAsc());
        }
        return buildDetail(tt);
    }

    @GetMapping("/{id}")
    public Map<String, Object> getOne(@PathVariable Long id) {
        Timetable tt = timetableRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Timetable not found"));
        return buildDetail(tt);
    }

    @PostMapping("/generate")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> generate(@RequestBody(required = false) GenerateTimetableReq req, Authentication auth) {
        User creator = userRepo.findByUsername(auth.getName()).orElse(null);
        GenerateTimetableReq effective = req != null ? req : new GenerateTimetableReq(null, "Fall-2026", 15, true, null);
        return optimizationService.generateAndPersist(effective, creator);
    }

    @PostMapping("/simulate-conflict")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> simulateConflict(@RequestBody(required = false) SimulateConflictReq req, Authentication auth) {
        User actor = userRepo.findByUsername(auth.getName()).orElse(null);
        SimulateConflictReq effective = req != null ? req : new SimulateConflictReq(null, null, null, null, null);
        return optimizationService.simulateConflictAndRepair(effective, actor);
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public Timetable publish(@PathVariable Long id) {
        return optimizationService.publishTimetable(id);
    }

    @GetMapping("/repair-history")
    public List<RepairHistory> allRepairs() {
        return repairRepo.findAllByOrderByCreatedAtDesc();
    }

    private Map<String, Object> buildDetail(Timetable tt) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("published", "PUBLISHED".equals(tt.getStatus()));
        out.put("timetable", tt);
        out.put("allocations", allocRepo.findByTimetableId(tt.getId()).stream().map(optimizationService::toAllocationDto).toList());
        out.put("studentSections", ttSecRepo.findByTimetableId(tt.getId()).stream().map(optimizationService::toStudentSectionDto).toList());
        out.put("conflictReports", conflictRepo.findByTimetableId(tt.getId()));
        out.put("repairHistory", repairRepo.findByTimetableIdOrderByCreatedAtDesc(tt.getId()));
        out.put("timeSlots", slotRepo.findAllByOrderByDayOfWeekAscSlotIndexAsc());
        return out;
    }
}
