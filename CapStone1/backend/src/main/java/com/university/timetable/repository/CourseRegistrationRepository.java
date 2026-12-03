package com.university.timetable.repository;

import com.university.timetable.entity.CourseRegistration;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRegistrationRepository extends JpaRepository<CourseRegistration, Long> {
    List<CourseRegistration> findBySemester(String semester);
    List<CourseRegistration> findByStudentId(Long studentId);
    List<CourseRegistration> findByStudentIdAndSemester(Long studentId, String semester);
}
