package com.university.timetable.repository;

import com.university.timetable.entity.FacultyAvailability;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyAvailabilityRepository extends JpaRepository<FacultyAvailability, Long> {
    List<FacultyAvailability> findByFacultyId(Long facultyId);
    Optional<FacultyAvailability> findByFacultyIdAndTimeSlotId(Long facultyId, Long timeSlotId);
}
