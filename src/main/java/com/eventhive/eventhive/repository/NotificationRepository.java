package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop20ByUser_IdOrderByCreatedAtDescIdDesc(Long userId);

    long countByUser_IdAndReadFalse(Long userId);

    List<Notification> findByUser_IdAndReadFalse(Long userId);
}
