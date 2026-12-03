package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.Notification;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.NotificationRepository;
import com.eventhive.eventhive.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    // Store one in-app notification for a specific user
    public void notifyUser(User user, String type, String message) {
        if (user == null || user.getId() == null || message == null || message.trim().isEmpty()) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type != null && !type.trim().isEmpty() ? type.trim() : "INFO");
        notification.setMessage(message.trim());
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    // Notify all admin accounts (e.g., when an organizer submits an event)
    public void notifyAdmins(String type, String message) {
        List<User> admins = userRepository.findByRoleIgnoreCase("ADMIN");
        for (User admin : admins) {
            notifyUser(admin, type, message);
        }
    }

    public List<Notification> getRecentNotifications(Long userId) {
        return notificationRepository.findTop20ByUser_IdOrderByCreatedAtDescIdDesc(userId);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUser_IdAndReadFalse(userId);
    }

    // Mark a single notification as read after checking ownership
    public Notification markAsRead(User currentUser, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found."));

        if (!notification.getUser().getId().equals(currentUser.getId())) {
            throw new SecurityException("You can only mark your own notifications as read.");
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.save(notification);
        }
        return notification;
    }

    public int markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUser_IdAndReadFalse(userId);
        for (Notification notification : unread) {
            notification.setRead(true);
        }
        if (!unread.isEmpty()) {
            notificationRepository.saveAll(unread);
        }
        return unread.size();
    }
}
