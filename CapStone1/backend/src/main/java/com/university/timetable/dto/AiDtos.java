package com.university.timetable.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public class AiDtos {

    public record FacultyIn(Long id, String name, @JsonProperty("employee_code") String employeeCode,
                            @JsonProperty("department_code") String departmentCode,
                            @JsonProperty("max_weekly_hours") Integer maxWeeklyHours) {}

    public record StudentIn(Long id, String name, @JsonProperty("roll_number") String rollNumber,
                            @JsonProperty("completed_course_codes") List<String> completedCourseCodes) {}

    public record CourseIn(Long id, String code, String name, @JsonProperty("weekly_hours") Integer weeklyHours,
                           @JsonProperty("session_duration_slots") Integer sessionDurationSlots,
                           @JsonProperty("max_section_capacity") Integer maxSectionCapacity,
                           @JsonProperty("course_type") String courseType,
                           @JsonProperty("prerequisite_course_id") Long prerequisiteCourseId,
                           @JsonProperty("prerequisite_course_code") String prerequisiteCourseCode,
                           @JsonProperty("assigned_faculty_id") Long assignedFacultyId,
                           @JsonProperty("color_hex") String colorHex) {}

    public record SectionIn(Long id, @JsonProperty("course_id") Long courseId,
                            @JsonProperty("section_code") String sectionCode,
                            @JsonProperty("faculty_id") Long facultyId,
                            @JsonProperty("max_capacity") Integer maxCapacity) {}

    public record RegistrationIn(@JsonProperty("student_id") Long studentId,
                                 @JsonProperty("course_id") Long courseId) {}

    public record ClassroomIn(Long id, @JsonProperty("room_code") String roomCode, String building,
                              Integer capacity, @JsonProperty("room_type") String roomType,
                              @JsonProperty("is_available") Boolean isAvailable) {}

    public record TimeSlotIn(Long id, @JsonProperty("day_of_week") String dayOfWeek,
                             @JsonProperty("slot_index") Integer slotIndex,
                             @JsonProperty("start_time") String startTime,
                             @JsonProperty("end_time") String endTime,
                             String label, @JsonProperty("is_break") Boolean isBreak) {}

    public record FacultyAvailIn(@JsonProperty("faculty_id") Long facultyId,
                                 @JsonProperty("time_slot_id") Long timeSlotId,
                                 String status) {}

    public record AllocationDto(
            @JsonProperty("course_id") Long courseId,
            @JsonProperty("course_code") String courseCode,
            @JsonProperty("course_name") String courseName,
            @JsonProperty("section_id") Long sectionId,
            @JsonProperty("section_code") String sectionCode,
            @JsonProperty("faculty_id") Long facultyId,
            @JsonProperty("faculty_name") String facultyName,
            @JsonProperty("classroom_id") Long classroomId,
            @JsonProperty("room_code") String roomCode,
            @JsonProperty("time_slot_id") Long timeSlotId,
            @JsonProperty("slot_label") String slotLabel,
            @JsonProperty("day_of_week") String dayOfWeek,
            @JsonProperty("slot_index") Integer slotIndex,
            @JsonProperty("duration_slots") Integer durationSlots,
            @JsonProperty("is_repaired") Boolean isRepaired,
            @JsonProperty("color_hex") String colorHex,
            String notes
    ) {}

    public record StudentSectionDto(
            @JsonProperty("student_id") Long studentId,
            @JsonProperty("student_name") String studentName,
            @JsonProperty("roll_number") String rollNumber,
            @JsonProperty("course_id") Long courseId,
            @JsonProperty("course_code") String courseCode,
            @JsonProperty("section_id") Long sectionId,
            @JsonProperty("section_code") String sectionCode
    ) {}

    public record ConflictReportDto(
            @JsonProperty("conflict_type") String conflictType,
            String severity,
            @JsonProperty("entity_description") String entityDescription,
            @JsonProperty("affected_students") String affectedStudents,
            @JsonProperty("affected_faculty") String affectedFaculty,
            @JsonProperty("affected_courses") String affectedCourses,
            @JsonProperty("affected_classroom") String affectedClassroom,
            @JsonProperty("time_slot_label") String timeSlotLabel,
            String explanation,
            String status
    ) {}

    public record RepairHistoryDto(
            @JsonProperty("repair_action") String repairAction,
            @JsonProperty("original_allocation_summary") String originalAllocationSummary,
            @JsonProperty("repaired_allocation_summary") String repairedAllocationSummary,
            String explanation,
            String reason,
            @JsonProperty("delta_cost") Integer deltaCost,
            @JsonProperty("applied_automatically") Boolean appliedAutomatically
    ) {}

    public record MetricsDto(
            @JsonProperty("fitness_score") Double fitnessScore,
            @JsonProperty("hard_violations") Integer hardViolations,
            @JsonProperty("soft_penalty") Integer softPenalty,
            @JsonProperty("preferred_slots_matched") Integer preferredSlotsMatched,
            @JsonProperty("preferred_slots_total") Integer preferredSlotsTotal,
            @JsonProperty("student_idle_gaps") Integer studentIdleGaps,
            @JsonProperty("faculty_workload_std") Double facultyWorkloadStd,
            @JsonProperty("room_utilization_pct") Double roomUtilizationPct,
            @JsonProperty("unchanged_allocations_pct") Double unchangedAllocationsPct,
            @JsonProperty("solve_time_ms") Integer solveTimeMs
    ) {}

    public record OptimizationRequest(
            String semester,
            @JsonProperty("time_limit_seconds") Integer timeLimitSeconds,
            @JsonProperty("minimize_changes") Boolean minimizeChanges,
            List<FacultyIn> faculty,
            List<StudentIn> students,
            List<CourseIn> courses,
            List<SectionIn> sections,
            List<RegistrationIn> registrations,
            List<ClassroomIn> classrooms,
            @JsonProperty("time_slots") List<TimeSlotIn> timeSlots,
            @JsonProperty("faculty_availability") List<FacultyAvailIn> facultyAvailability,
            @JsonProperty("existing_allocations") List<AllocationDto> existingAllocations,
            @JsonProperty("existing_section_assignments") List<StudentSectionDto> existingSectionAssignments
    ) {}

    public record RepairRequest(
            OptimizationRequest problem,
            @JsonProperty("broken_allocations") List<AllocationDto> brokenAllocations,
            @JsonProperty("broken_section_assignments") List<StudentSectionDto> brokenSectionAssignments
    ) {}

    public record OptimizationResponse(
            String status,
            String message,
            List<AllocationDto> allocations,
            @JsonProperty("student_section_assignments") List<StudentSectionDto> studentSectionAssignments,
            @JsonProperty("before_allocations") List<AllocationDto> beforeAllocations,
            @JsonProperty("after_allocations") List<AllocationDto> afterAllocations,
            @JsonProperty("detected_conflicts") List<ConflictReportDto> detectedConflicts,
            @JsonProperty("repair_history") List<RepairHistoryDto> repairHistory,
            @JsonProperty("unresolved_conflicts") List<ConflictReportDto> unresolvedConflicts,
            MetricsDto metrics,
            @JsonProperty("section_enrollment_counts") Map<Long, Integer> sectionEnrollmentCounts
    ) {}
}
