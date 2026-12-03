package com.university.timetable.repository;

import com.university.timetable.entity.Timetable;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {
    List<Timetable> findAllByOrderByVersionNumberDescCreatedAtDesc();
    Optional<Timetable> findTopByStatusOrderByPublishedAtDesc(String status);
    Optional<Timetable> findTopBySemesterOrderByVersionNumberDesc(String semester);
}
