package com.university.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "timetable_allocations")
public class TimetableAllocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "timetable_id", nullable = false)
    private Timetable timetable;

    @ManyToOne(optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private StudentSection section;

    @ManyToOne(optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(optional = false)
    @JoinColumn(name = "classroom_id", nullable = false)
    private Classroom classroom;

    @ManyToOne(optional = false)
    @JoinColumn(name = "time_slot_id", nullable = false)
    private TimeSlot timeSlot;

    @Column(name = "duration_slots", nullable = false)
    private Integer durationSlots = 1;

    @Column(name = "is_repaired", nullable = false)
    private Boolean isRepaired = false;

    @Column(name = "color_hex", nullable = false, length = 16)
    private String colorHex = "#3B82F6";

    @Column(length = 255)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Timetable getTimetable() { return timetable; }
    public void setTimetable(Timetable timetable) { this.timetable = timetable; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public StudentSection getSection() { return section; }
    public void setSection(StudentSection section) { this.section = section; }
    public Faculty getFaculty() { return faculty; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }
    public Classroom getClassroom() { return classroom; }
    public void setClassroom(Classroom classroom) { this.classroom = classroom; }
    public TimeSlot getTimeSlot() { return timeSlot; }
    public void setTimeSlot(TimeSlot timeSlot) { this.timeSlot = timeSlot; }
    public Integer getDurationSlots() { return durationSlots; }
    public void setDurationSlots(Integer durationSlots) { this.durationSlots = durationSlots; }
    public Boolean getIsRepaired() { return isRepaired; }
    public void setIsRepaired(Boolean isRepaired) { this.isRepaired = isRepaired; }
    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
