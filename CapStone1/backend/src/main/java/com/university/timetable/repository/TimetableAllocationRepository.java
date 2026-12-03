package com.university.timetable.repository;

import com.university.timetable.entity.TimetableAllocation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimetableAllocationRepository extends JpaRepository<TimetableAllocation, Long> {
    List<TimetableAllocation> findByTimetableId(Long timetableId);
    List<TimetableAllocation> findByTimetableIdAndFacultyId(Long timetableId, Long facultyId);
}
