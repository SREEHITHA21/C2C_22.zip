package com.university.timetable.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "repair_history")
public class RepairHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "timetable_id", nullable = false)
    private Timetable timetable;

    @ManyToOne
    @JoinColumn(name = "conflict_report_id")
    private ConflictReport conflictReport;

    @Column(name = "repair_action", nullable = false, length = 120)
    private String repairAction;

    @Column(name = "original_allocation_summary", nullable = false, columnDefinition = "TEXT")
    private String originalAllocationSummary;

    @Column(name = "repaired_allocation_summary", nullable = false, columnDefinition = "TEXT")
    private String repairedAllocationSummary;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "delta_cost", nullable = false)
    private Integer deltaCost = 0;

    @Column(name = "applied_automatically", nullable = false)
    private Boolean appliedAutomatically = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Timetable getTimetable() { return timetable; }
    public void setTimetable(Timetable timetable) { this.timetable = timetable; }
    public ConflictReport getConflictReport() { return conflictReport; }
    public void setConflictReport(ConflictReport conflictReport) { this.conflictReport = conflictReport; }
    public String getRepairAction() { return repairAction; }
    public void setRepairAction(String repairAction) { this.repairAction = repairAction; }
    public String getOriginalAllocationSummary() { return originalAllocationSummary; }
    public void setOriginalAllocationSummary(String originalAllocationSummary) { this.originalAllocationSummary = originalAllocationSummary; }
    public String getRepairedAllocationSummary() { return repairedAllocationSummary; }
    public void setRepairedAllocationSummary(String repairedAllocationSummary) { this.repairedAllocationSummary = repairedAllocationSummary; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Integer getDeltaCost() { return deltaCost; }
    public void setDeltaCost(Integer deltaCost) { this.deltaCost = deltaCost; }
    public Boolean getAppliedAutomatically() { return appliedAutomatically; }
    public void setAppliedAutomatically(Boolean appliedAutomatically) { this.appliedAutomatically = appliedAutomatically; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
