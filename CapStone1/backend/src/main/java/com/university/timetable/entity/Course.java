package com.university.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "courses")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false, unique = true, length = 24)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private Integer credits = 3;

    @Column(name = "weekly_hours", nullable = false)
    private Integer weeklyHours = 3;

    @Column(name = "session_duration_slots", nullable = false)
    private Integer sessionDurationSlots = 1;

    @Column(name = "max_section_capacity", nullable = false)
    private Integer maxSectionCapacity = 40;

    @Column(name = "course_type", nullable = false, length = 20)
    private String courseType = "LECTURE";

    @ManyToOne
    @JoinColumn(name = "prerequisite_course_id")
    private Course prerequisiteCourse;

    @ManyToOne
    @JoinColumn(name = "assigned_faculty_id")
    private Faculty assignedFaculty;

    @Column(name = "color_hex", nullable = false, length = 16)
    private String colorHex = "#3B82F6";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getCredits() { return credits; }
    public void setCredits(Integer credits) { this.credits = credits; }
    public Integer getWeeklyHours() { return weeklyHours; }
    public void setWeeklyHours(Integer weeklyHours) { this.weeklyHours = weeklyHours; }
    public Integer getSessionDurationSlots() { return sessionDurationSlots; }
    public void setSessionDurationSlots(Integer sessionDurationSlots) { this.sessionDurationSlots = sessionDurationSlots; }
    public Integer getMaxSectionCapacity() { return maxSectionCapacity; }
    public void setMaxSectionCapacity(Integer maxSectionCapacity) { this.maxSectionCapacity = maxSectionCapacity; }
    public String getCourseType() { return courseType; }
    public void setCourseType(String courseType) { this.courseType = courseType; }
    public Course getPrerequisiteCourse() { return prerequisiteCourse; }
    public void setPrerequisiteCourse(Course prerequisiteCourse) { this.prerequisiteCourse = prerequisiteCourse; }
    public Faculty getAssignedFaculty() { return assignedFaculty; }
    public void setAssignedFaculty(Faculty assignedFaculty) { this.assignedFaculty = assignedFaculty; }
    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }
}
