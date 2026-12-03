package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.EventService;
import com.eventhive.eventhive.service.NotificationService;
import com.eventhive.eventhive.service.UserService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final UserService userService;
    private final NotificationService notificationService;

    public EventController(EventService eventService,
                           UserService userService,
                           NotificationService notificationService) {
        this.eventService = eventService;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    // Return approved events for public view
    @GetMapping
    public List<Event> getAllEvents() {
        return eventService.getApprovedEvents();
    }

    // Return events created by the logged-in organizer
    @GetMapping("/my")
    public ResponseEntity<?> getMyEvents(HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        if (!isManager(currentUser)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Only organizers or admins can view managed events."));
        }

        return ResponseEntity.ok(eventService.getEventsByOrganizer(currentUser.getId()));
    }

    // Return event by ID (unapproved events are visible only to their organizer or admin)
    @GetMapping("/{id}")
    public ResponseEntity<?> getEventById(@PathVariable Long id, HttpSession session) {
        Optional<Event> eventOpt = eventService.getEventById(id);
        if (eventOpt.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "Event not found."));
        }

        Event event = eventOpt.get();
        if (!"APPROVED".equalsIgnoreCase(event.getApprovalStatus())) {
            User currentUser = getSessionUser(session);
            boolean isAdmin = currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.getRole());
            boolean isOwner = currentUser != null && currentUser.getId().equals(event.getOrganizerId());
            if (!isAdmin && !isOwner) {
                return ResponseEntity.status(403)
                        .body(Map.of("message", "This event is not publicly available yet."));
            }
        }

        return ResponseEntity.ok(event);
    }

    // Add a new event (organizer events wait for admin approval)
    @PostMapping
    public ResponseEntity<?> createEvent(@RequestBody Event event, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }
        if (!isManager(currentUser)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Only organizers or admins can create events."));
        }

        try {
            eventService.validateEvent(event);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }

        event.setId(null);
        event.setOrganizer(currentUser);
        if (event.getOrganizerName() == null || event.getOrganizerName().trim().isEmpty()) {
            event.setOrganizerName(currentUser.getFullName());
        } else {
            event.setOrganizerName(event.getOrganizerName().trim());
        }

        if ("ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            event.setApprovalStatus("APPROVED");
        } else {
            event.setApprovalStatus("PENDING");
        }

        Event saved = eventService.saveEvent(event);
        if ("PENDING".equalsIgnoreCase(saved.getApprovalStatus())) {
            notificationService.notifyAdmins(
                    "EVENT_SUBMISSION",
                    currentUser.getFullName() + " submitted '" + saved.getEventName() + "' for approval."
            );
        }
        return ResponseEntity.ok(saved);
    }

    // Update an event (only its organizer or an admin)
    @PutMapping("/{id}")
    public ResponseEntity<?> updateEvent(@PathVariable Long id,
                                         @RequestBody Event updatedEvent,
                                         HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }
        if (!isManager(currentUser)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Only organizers or admins can update events."));
        }

        Optional<Event> existingOpt = eventService.getEventById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "Event not found."));
        }

        Event existingEvent = existingOpt.get();
        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUser.getRole());
        boolean isOwner = currentUser.getId().equals(existingEvent.getOrganizerId());
        if (!isAdmin && !isOwner) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "You can only edit your own events."));
        }

        try {
            eventService.validateEvent(updatedEvent);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }

        existingEvent.setEventName(updatedEvent.getEventName());
        existingEvent.setDescription(updatedEvent.getDescription());
        existingEvent.setCategory(updatedEvent.getCategory());
        existingEvent.setVenue(updatedEvent.getVenue());
        existingEvent.setStartDateTime(updatedEvent.getStartDateTime());
        existingEvent.setEndDateTime(updatedEvent.getEndDateTime());
        existingEvent.setRegistrationDeadline(updatedEvent.getRegistrationDeadline());
        existingEvent.setCapacity(updatedEvent.getCapacity());
        existingEvent.setPaid(updatedEvent.isPaid());
        existingEvent.setFee(updatedEvent.getFee());

        if (updatedEvent.getOrganizerName() != null && !updatedEvent.getOrganizerName().trim().isEmpty()) {
            existingEvent.setOrganizerName(updatedEvent.getOrganizerName().trim());
        }

        // Edited organizer events return to PENDING for admin review
        if (!isAdmin) {
            existingEvent.setApprovalStatus("PENDING");
        }

        Event saved = eventService.saveEvent(existingEvent);
        if ("PENDING".equalsIgnoreCase(saved.getApprovalStatus())) {
            notificationService.notifyAdmins(
                    "EVENT_SUBMISSION",
                    currentUser.getFullName() + " updated '" + saved.getEventName() + "' (pending approval)."
            );
        }
        return ResponseEntity.ok(saved);
    }

    // Delete an event (only its organizer or an admin)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteEvent(@PathVariable Long id, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }
        if (!isManager(currentUser)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Only organizers or admins can delete events."));
        }

        Optional<Event> existingOpt = eventService.getEventById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "Event not found."));
        }

        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUser.getRole());
        boolean isOwner = currentUser.getId().equals(existingOpt.get().getOrganizerId());
        if (!isAdmin && !isOwner) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "You can only delete your own events."));
        }

        try {
            eventService.deleteEvent(id);
            return ResponseEntity.ok(Map.of("message", "Event deleted successfully!"));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Approve or reject an event (admin only)
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateApprovalStatus(@PathVariable Long id,
                                                  @RequestBody ApprovalStatusRequest request,
                                                  HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Only admins can approve or reject events."));
        }

        Optional<Event> existingOpt = eventService.getEventById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "Event not found."));
        }

        String nextStatus = request.approvalStatus == null ? "" : request.approvalStatus.trim().toUpperCase();
        Event event = existingOpt.get();
        event.setApprovalStatus(nextStatus);
        Event saved = eventService.saveEvent(event);
        notificationService.notifyUser(
                saved.getOrganizer(),
                "EVENT_APPROVAL",
                "Your event '" + saved.getEventName() + "' was " + nextStatus + " by an admin."
        );
        return ResponseEntity.ok(saved);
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

    private boolean isManager(User user) {
        String role = user.getRole();
        return "ORGANIZER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    public static class ApprovalStatusRequest {
        public String approvalStatus;
    }
}
