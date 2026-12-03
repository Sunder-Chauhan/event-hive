package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.Notification;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.NotificationService;
import com.eventhive.eventhive.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    // Fetch recent in-app notifications and unread count (polled by dashboards)
    @GetMapping("/my")
    public ResponseEntity<?> getMyNotifications(HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        List<Notification> list = notificationService.getRecentNotifications(currentUser.getId());
        long unreadCount = notificationService.getUnreadCount(currentUser.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("unreadCount", unreadCount);
        result.put("notifications", list);
        return ResponseEntity.ok(result);
    }

    // Lightweight unread badge count endpoint
    @GetMapping("/unread-count")
    public ResponseEntity<?> getUnreadCount(HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        return ResponseEntity.ok(Map.of(
                "unreadCount", notificationService.getUnreadCount(currentUser.getId())
        ));
    }

    // Mark one notification read (only its owner)
    @PatchMapping("/{id}/read")
    public ResponseEntity<?> markNotificationRead(@PathVariable Long id, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        try {
            Notification updated = notificationService.markAsRead(currentUser, id);
            long unreadCount = notificationService.getUnreadCount(currentUser.getId());
            return ResponseEntity.ok(Map.of(
                    "id", updated.getId(),
                    "read", updated.isRead(),
                    "unreadCount", unreadCount
            ));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        }
    }

    // Mark all notifications read for current user
    @PatchMapping("/read-all")
    public ResponseEntity<?> markAllRead(HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        int updatedCount = notificationService.markAllAsRead(currentUser.getId());
        return ResponseEntity.ok(Map.of(
                "message", "All notifications marked as read.",
                "updatedCount", updatedCount,
                "unreadCount", 0
        ));
    }

    private User getSessionUser(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return null;
        }
        Optional<User> userOpt = userService.findById((Long) userIdObj);
        if (userOpt.isEmpty()) {
            session.invalidate();
            return null;
        }
        return userOpt.get();
    }
}
