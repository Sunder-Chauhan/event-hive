package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.TicketService;
import com.eventhive.eventhive.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final UserService userService;

    public TicketController(TicketService ticketService, UserService userService) {
        this.ticketService = ticketService;
        this.userService = userService;
    }

    // Serve QR ticket PNG for a confirmed student registration
    @GetMapping("/{registrationId}/qr")
    public ResponseEntity<?> getTicketQr(@PathVariable Long registrationId, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        try {
            byte[] pngBytes = ticketService.generateQrPng(currentUser, registrationId);
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .cacheControl(CacheControl.noStore())
                    .body(pngBytes);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // Admin QR / manual ticket check-in validation
    @PostMapping("/check-in")
    public ResponseEntity<?> checkInTicket(@RequestBody Map<String, Object> body, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Access denied. Admin role required for ticket check-in."));
        }

        String ticketCode = body.get("ticketCode") != null ? String.valueOf(body.get("ticketCode")) : "";
        Long eventId = null;
        if (body.get("eventId") != null && !String.valueOf(body.get("eventId")).trim().isEmpty()) {
            try {
                eventId = Long.valueOf(String.valueOf(body.get("eventId")).trim());
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body(Map.of("message", "Invalid event selection."));
            }
        }

        Map<String, Object> result = ticketService.checkInTicket(currentUser, ticketCode, eventId);
        int status = (int) result.remove("httpStatus");
        return ResponseEntity.status(status).body(result);
    }

    // Admin live attendance count for a selected event
    @GetMapping("/event-summary/{eventId}")
    public ResponseEntity<?> getEventCheckInSummary(@PathVariable Long eventId, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "Access denied. Admin role required."));
        }

        return ResponseEntity.ok(ticketService.getEventCheckInSummary(eventId));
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
