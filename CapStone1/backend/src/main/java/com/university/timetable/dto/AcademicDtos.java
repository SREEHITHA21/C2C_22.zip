package com.university.timetable.dto;

import java.util.List;

public class AcademicDtos {
    public record CreateDepartmentReq(String code, String name, String building) {}
    public record CreateFacultyReq(String username, String email, String fullName, String password, Long departmentId, String employeeCode, String designation, Integer maxWeeklyHours, String specialization) {}
    public record CreateStudentReq(String username, String email, String fullName, String password, Long departmentId, String rollNumber, Integer semester, Integer batchYear, String completedCourseCodes) {}
    public record CreateCourseReq(Long departmentId, String code, String name, Integer credits, Integer weeklyHours, Integer sessionDurationSlots, Integer maxSectionCapacity, String courseType, Long prerequisiteCourseId, Long assignedFacultyId, String colorHex) {}
    public record CreateSectionReq(Long courseId, String sectionCode, Long facultyId, Integer maxCapacity) {}
    public record CreateClassroomReq(String roomCode, String building, Integer capacity, String roomType, Boolean isAvailable, String equipment) {}
    public record CreateTimeSlotReq(String dayOfWeek, Integer slotIndex, String startTime, String endTime, String label, Boolean isBreak) {}
    public record CreateRegistrationReq(Long studentId, Long courseId, String semester) {}
    public record AvailabilityItemReq(Long timeSlotId, String availabilityStatus, String notes) {}
    public record UpdateAvailabilityReq(List<AvailabilityItemReq> items) {}
    public record GenerateTimetableReq(String name, String semester, Integer timeLimitSeconds, Boolean minimizeChanges, Long baseTimetableId) {}
    public record SimulateConflictReq(Long timetableId, Long sectionAId, Long sectionBId, Long timeSlotId, Long classroomId) {}
}
