package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.Payment;
import com.eventhive.eventhive.entity.Registration;
import com.eventhive.eventhive.entity.Ticket;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.EventService;
import com.eventhive.eventhive.service.PaymentService;
import com.eventhive.eventhive.service.RegistrationService;
import com.eventhive.eventhive.service.TicketService;
import com.eventhive.eventhive.service.UserService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class RegistrationController {

    private final RegistrationService registrationService;
    private final UserService userService;
    private final EventService eventService;
    private final PaymentService paymentService;
    private final TicketService ticketService;

    public RegistrationController(RegistrationService registrationService,
                                  UserService userService,
                                  EventService eventService,
                                  PaymentService paymentService,
                                  TicketService ticketService) {
        this.registrationService = registrationService;
        this.userService = userService;
        this.eventService = eventService;
        this.paymentService = paymentService;
        this.ticketService = ticketService;
    }

    // Register the logged-in student for an event
    @PostMapping("/events/{eventId}/registrations")
    public ResponseEntity<?> registerForEvent(@PathVariable Long eventId, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in as a student to register."));
        }

        try {
            Registration saved = registrationService.registerStudent(currentUser, eventId);
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Registration confirmed!");
            response.put("registrationId", saved.getId());
            response.put("eventId", saved.getEvent().getId());
            response.put("eventName", saved.getEvent().getEventName());
            response.put("status", saved.getStatus());
            response.put("registrationDate", saved.getRegistrationDate());
            ticketService.findByRegistrationId(saved.getId()).ifPresent(ticket -> {
                response.put("ticketCode", ticket.getTicketCode());
                response.put("ticketStatus", ticket.getStatus());
            });
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // List all registrations belonging to the logged-in student
    @GetMapping("/registrations/my")
    public ResponseEntity<?> getMyRegistrations(HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }
        if (!"STUDENT".equalsIgnoreCase(currentUser.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Only student accounts have registrations."));
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (Registration reg : registrationService.getStudentRegistrations(currentUser.getId())) {
            Event event = reg.getEvent();
            Map<String, Object> item = new HashMap<>();
            item.put("id", reg.getId());
            item.put("status", reg.getStatus());
            item.put("registrationDate", reg.getRegistrationDate());
            item.put("eventId", event.getId());
            item.put("eventName", event.getEventName());
            item.put("category", event.getCategory());
            item.put("venue", event.getVenue());
            item.put("startDateTime", event.getStartDateTime());
            item.put("endDateTime", event.getEndDateTime());
            item.put("eventStatus", event.getStatus());
            item.put("paid", event.isPaid());
            item.put("fee", event.getFee());
            Optional<Payment> paymentOpt = paymentService.getLatestPaymentForRegistration(reg.getId());
            if (paymentOpt.isPresent()) {
                Payment payment = paymentOpt.get();
                item.put("paymentStatus", payment.getStatus());
                item.put("paymentMode", payment.getPaymentMode());
                item.put("providerOrderId", payment.getProviderOrderId());
                item.put("providerPaymentId", payment.getProviderPaymentId());
            }
            if ("CONFIRMED".equalsIgnoreCase(reg.getStatus())) {
                ticketService.getOrIssueTicketForConfirmed(reg).ifPresent(ticket -> {
                    item.put("ticketCode", ticket.getTicketCode());
                    item.put("ticketStatus", ticket.getStatus());
                    item.put("checkedInAt", ticket.getCheckedInAt());
                    item.put("qrImageUrl", "/api/tickets/" + reg.getId() + "/qr");
                });
            }
            list.add(item);
        }

        return ResponseEntity.ok(list);
    }

    // Cancel a student's own registration
    @DeleteMapping("/registrations/{id}")
    public ResponseEntity<?> cancelRegistration(@PathVariable Long id, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        try {
            Registration cancelled = registrationService.cancelRegistration(currentUser, id);
            return ResponseEntity.ok(Map.of(
                    "message", "Registration cancelled.",
                    "id", cancelled.getId(),
                    "status", cancelled.getStatus()
            ));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // List participants for an event (only its organizer or an admin)
    @GetMapping("/events/{eventId}/registrations")
    public ResponseEntity<?> getEventParticipants(@PathVariable Long eventId, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        Optional<Event> eventOpt = eventService.getEventById(eventId);
        if (eventOpt.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "Event not found."));
        }

        Event event = eventOpt.get();
        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUser.getRole());
        boolean isOwner = "ORGANIZER".equalsIgnoreCase(currentUser.getRole())
                && currentUser.getId().equals(event.getOrganizerId());

        if (!isAdmin && !isOwner) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Only the event organizer or an admin can view participants."));
        }

        List<Map<String, Object>> participants = new ArrayList<>();
        for (Registration reg : registrationService.getEventParticipants(eventId)) {
            Map<String, Object> item = new HashMap<>();
            item.put("registrationId", reg.getId());
            item.put("studentName", reg.getStudent().getFullName());
            item.put("studentEmail", reg.getStudent().getEmail());
            item.put("rollNo", reg.getStudent().getRollNo());
            item.put("course", reg.getStudent().getCourse());
            item.put("batch", reg.getStudent().getBatch());
            item.put("status", reg.getStatus());
            item.put("registrationDate", reg.getRegistrationDate());
            ticketService.findByRegistrationId(reg.getId()).ifPresent(ticket -> {
                item.put("ticketStatus", ticket.getStatus());
                item.put("checkedInAt", ticket.getCheckedInAt());
            });
            participants.add(item);
        }

        return ResponseEntity.ok(participants);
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
