package com.university.timetable.repository;

import com.university.timetable.entity.StudentSection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentSectionRepository extends JpaRepository<StudentSection, Long> {
    List<StudentSection> findByCourseId(Long courseId);
}
