package com.university.timetable.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "timetables")
public class Timetable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 32)
    private String semester = "Fall-2026";

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber = 1;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @ManyToOne
    @JoinColumn(name = "parent_timetable_id")
    private Timetable parentTimetable;

    @Column(name = "fitness_score", nullable = false)
    private Double fitnessScore = 0.0;

    @Column(name = "hard_violations", nullable = false)
    private Integer hardViolations = 0;

    @Column(name = "soft_penalty", nullable = false)
    private Integer softPenalty = 0;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @ManyToOne
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "published_at")
    private Instant publishedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Timetable getParentTimetable() { return parentTimetable; }
    public void setParentTimetable(Timetable parentTimetable) { this.parentTimetable = parentTimetable; }
    public Double getFitnessScore() { return fitnessScore; }
    public void setFitnessScore(Double fitnessScore) { this.fitnessScore = fitnessScore; }
    public Integer getHardViolations() { return hardViolations; }
    public void setHardViolations(Integer hardViolations) { this.hardViolations = hardViolations; }
    public Integer getSoftPenalty() { return softPenalty; }
    public void setSoftPenalty(Integer softPenalty) { this.softPenalty = softPenalty; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
