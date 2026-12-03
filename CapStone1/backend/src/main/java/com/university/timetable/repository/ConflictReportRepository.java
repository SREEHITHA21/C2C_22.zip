package com.university.timetable.repository;

import com.university.timetable.entity.ConflictReport;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConflictReportRepository extends JpaRepository<ConflictReport, Long> {
    List<ConflictReport> findByTimetableId(Long timetableId);
}
