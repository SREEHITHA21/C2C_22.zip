package com.university.timetable.repository;

import com.university.timetable.entity.TimetableStudentSection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimetableStudentSectionRepository extends JpaRepository<TimetableStudentSection, Long> {
    List<TimetableStudentSection> findByTimetableId(Long timetableId);
    List<TimetableStudentSection> findByTimetableIdAndStudentId(Long timetableId, Long studentId);
}
