package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.EventRepository;
import com.eventhive.eventhive.repository.RegistrationRepository;
import com.eventhive.eventhive.repository.TicketRepository;
import com.eventhive.eventhive.service.EventService;
import com.eventhive.eventhive.service.UserService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;
    private final EventService eventService;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;

    public AdminController(UserService userService,
                           EventService eventService,
                           EventRepository eventRepository,
                           RegistrationRepository registrationRepository,
                           TicketRepository ticketRepository) {
        this.userService = userService;
        this.eventService = eventService;
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.ticketRepository = ticketRepository;
    }

    // Check whether the current session belongs to an admin
    private ResponseEntity<?> checkAdmin(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        Optional<User> currentUserOpt = userService.findById((Long) userIdObj);
        if (currentUserOpt.isEmpty()) {
            session.invalidate();
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Session expired. Please log in again."));
        }

        if (!"ADMIN".equalsIgnoreCase(currentUserOpt.get().getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Access denied. Admin role required."));
        }

        return null;
    }

    // Return user counts, event counts, and user list for admin dashboard
    @GetMapping("/overview")
    public ResponseEntity<?> getAdminOverview(HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }

        List<Map<String, Object>> userSummaries = new ArrayList<>();
        for (User user : userService.getAllUsers()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", user.getId());
            item.put("fullName", user.getFullName());
            item.put("email", user.getEmail());
            item.put("role", user.getRole());
            item.put("rollNo", user.getRollNo());
            item.put("course", user.getCourse());
            item.put("batch", user.getBatch());
            item.put("clubId", user.getClubId());
            item.put("createdAt", user.getCreatedAt());
            userSummaries.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("studentCount", userService.countByRole("STUDENT"));
        result.put("organizerCount", userService.countByRole("ORGANIZER"));
        result.put("totalEvents", eventService.getAllEvents().size());
        result.put("pendingApprovalCount", eventService.countPendingApprovals());
        result.put("confirmedRegistrationCount", registrationRepository.countByStatusIgnoreCase("CONFIRMED"));
        result.put("checkedInCount", ticketRepository.countByStatusIgnoreCase("CHECKED_IN"));
        result.put("users", userSummaries);

        return ResponseEntity.ok(result);
    }

    // Return live MySQL-backed chart aggregates for the admin dashboard
    @GetMapping("/analytics")
    public ResponseEntity<?> getAdminAnalytics(HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }

        List<Map<String, Object>> eventsByCategory = new ArrayList<>();
        for (Object[] row : eventRepository.countEventsGroupedByCategory()) {
            Map<String, Object> item = new HashMap<>();
            item.put("category", String.valueOf(row[0]));
            item.put("count", ((Number) row[1]).longValue());
            eventsByCategory.add(item);
        }

        List<Event> approvedEvents = eventService.getApprovedEvents();
        approvedEvents.sort((a, b) -> Integer.compare(
                b.getRegisteredCount() != null ? b.getRegisteredCount() : 0,
                a.getRegisteredCount() != null ? a.getRegisteredCount() : 0
        ));

        List<Map<String, Object>> registrationsByEvent = new ArrayList<>();
        for (Event event : approvedEvents) {
            Map<String, Object> item = new HashMap<>();
            item.put("eventId", event.getId());
            item.put("eventName", event.getEventName());
            item.put("confirmedCount", event.getRegisteredCount() != null ? event.getRegisteredCount() : 0);
            item.put("capacity", event.getCapacity() != null ? event.getCapacity() : 0);
            registrationsByEvent.add(item);
        }

        Map<String, Object> analytics = new HashMap<>();
        analytics.put("confirmedRegistrationCount", registrationRepository.countByStatusIgnoreCase("CONFIRMED"));
        analytics.put("checkedInCount", ticketRepository.countByStatusIgnoreCase("CHECKED_IN"));
        analytics.put("eventsByCategory", eventsByCategory);
        analytics.put("registrationsByEvent", registrationsByEvent);
        return ResponseEntity.ok(analytics);
    }

    // Return all events (pending, approved, rejected) for admin review
    @GetMapping("/events")
    public ResponseEntity<?> getAllEventsForAdmin(HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }

        return ResponseEntity.ok(eventService.getAllEvents());
    }
}
