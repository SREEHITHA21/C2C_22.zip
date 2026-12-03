package com.university.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "timetable_student_sections", uniqueConstraints = @UniqueConstraint(columnNames = {"timetable_id", "student_id", "course_id"}))
public class TimetableStudentSection {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "timetable_id", nullable = false)
    private Timetable timetable;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private StudentSection section;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Timetable getTimetable() { return timetable; }
    public void setTimetable(Timetable timetable) { this.timetable = timetable; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public StudentSection getSection() { return section; }
    public void setSection(StudentSection section) { this.section = section; }
}
