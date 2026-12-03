package com.university.timetable.repository;

import com.university.timetable.entity.TimeSlot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {
    List<TimeSlot> findAllByOrderByDayOfWeekAscSlotIndexAsc();
}
