package com.university.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "students")
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "roll_number", nullable = false, unique = true, length = 32)
    private String rollNumber;

    @Column(nullable = false)
    private Integer semester = 5;

    @Column(name = "batch_year", nullable = false)
    private Integer batchYear = 2024;

    @Column(name = "completed_course_codes", length = 500)
    private String completedCourseCodes = "";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public Integer getSemester() { return semester; }
    public void setSemester(Integer semester) { this.semester = semester; }
    public Integer getBatchYear() { return batchYear; }
    public void setBatchYear(Integer batchYear) { this.batchYear = batchYear; }
    public String getCompletedCourseCodes() { return completedCourseCodes; }
    public void setCompletedCourseCodes(String completedCourseCodes) { this.completedCourseCodes = completedCourseCodes; }
}
