package com.university.timetable.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "course_registrations", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "course_id", "semester"}))
public class CourseRegistration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne
    @JoinColumn(name = "assigned_section_id")
    private StudentSection assignedSection;

    @Column(nullable = false, length = 32)
    private String semester = "Fall-2026";

    @Column(name = "registration_status", nullable = false, length = 24)
    private String registrationStatus = "REGISTERED";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public StudentSection getAssignedSection() { return assignedSection; }
    public void setAssignedSection(StudentSection assignedSection) { this.assignedSection = assignedSection; }
    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
    public String getRegistrationStatus() { return registrationStatus; }
    public void setRegistrationStatus(String registrationStatus) { this.registrationStatus = registrationStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
