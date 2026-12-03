package com.university.timetable.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "conflict_reports")
public class ConflictReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "timetable_id", nullable = false)
    private Timetable timetable;

    @Column(name = "conflict_type", nullable = false, length = 32)
    private String conflictType;

    @Column(nullable = false, length = 16)
    private String severity = "HARD";

    @Column(name = "entity_description", nullable = false, length = 255)
    private String entityDescription;

    @Column(name = "affected_students", columnDefinition = "TEXT")
    private String affectedStudents;

    @Column(name = "affected_faculty", length = 255)
    private String affectedFaculty;

    @Column(name = "affected_courses", length = 255)
    private String affectedCourses;

    @Column(name = "affected_classroom", length = 100)
    private String affectedClassroom;

    @Column(name = "time_slot_label", length = 80)
    private String timeSlotLabel;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(nullable = false, length = 20)
    private String status = "DETECTED";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Timetable getTimetable() { return timetable; }
    public void setTimetable(Timetable timetable) { this.timetable = timetable; }
    public String getConflictType() { return conflictType; }
    public void setConflictType(String conflictType) { this.conflictType = conflictType; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getEntityDescription() { return entityDescription; }
    public void setEntityDescription(String entityDescription) { this.entityDescription = entityDescription; }
    public String getAffectedStudents() { return affectedStudents; }
    public void setAffectedStudents(String affectedStudents) { this.affectedStudents = affectedStudents; }
    public String getAffectedFaculty() { return affectedFaculty; }
    public void setAffectedFaculty(String affectedFaculty) { this.affectedFaculty = affectedFaculty; }
    public String getAffectedCourses() { return affectedCourses; }
    public void setAffectedCourses(String affectedCourses) { this.affectedCourses = affectedCourses; }
    public String getAffectedClassroom() { return affectedClassroom; }
    public void setAffectedClassroom(String affectedClassroom) { this.affectedClassroom = affectedClassroom; }
    public String getTimeSlotLabel() { return timeSlotLabel; }
    public void setTimeSlotLabel(String timeSlotLabel) { this.timeSlotLabel = timeSlotLabel; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
