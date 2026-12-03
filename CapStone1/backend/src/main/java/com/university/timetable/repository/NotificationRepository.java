package com.university.timetable.repository;

import com.university.timetable.entity.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByTargetRoleInOrderByCreatedAtDesc(List<String> roles);
    List<Notification> findByUserIdOrTargetRoleInOrderByCreatedAtDesc(Long userId, List<String> roles);
}
