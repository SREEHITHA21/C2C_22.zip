package com.university.timetable.repository;

import com.university.timetable.entity.RepairHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairHistoryRepository extends JpaRepository<RepairHistory, Long> {
    List<RepairHistory> findByTimetableIdOrderByCreatedAtDesc(Long timetableId);
    List<RepairHistory> findAllByOrderByCreatedAtDesc();
}
