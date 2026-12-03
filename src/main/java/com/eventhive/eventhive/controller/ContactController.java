package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.ContactMessage;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.ContactService;
import com.eventhive.eventhive.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final ContactService contactService;
    private final UserService userService;

    public ContactController(ContactService contactService, UserService userService) {
        this.contactService = contactService;
        this.userService = userService;
    }

    /** Public endpoint accepting contact form inquiries for the campus team. */
    @PostMapping
    public ResponseEntity<?> submitContactForm(@RequestBody ContactRequest request) {
        try {
            ContactMessage saved = contactService.submitInquiry(
                    request.name,
                    request.email,
                    request.subject,
                    request.message
            );
            return ResponseEntity.ok(Map.of(
                    "id", saved.getId(),
                    "status", saved.getStatus(),
                    "contactEmail", contactService.getContactInboxEmail(),
                    "message", "Message sent! Our campus team at " + contactService.getContactInboxEmail() + " will review it shortly."
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /** Admin-only list of submitted contact form inquiries. */
    @GetMapping
    public ResponseEntity<?> getAllContactMessages(HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }
        return ResponseEntity.ok(contactService.getAllInquiries());
    }

    /** Admin-only update of inquiry status (NEW / RESOLVED). */
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateInquiryStatus(@PathVariable Long id,
                                                 @RequestBody StatusUpdateRequest request,
                                                 HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }
        try {
            return ResponseEntity.ok(contactService.updateStatus(id, request.status));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /** Admin-only deletion of a contact inquiry. */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteInquiry(@PathVariable Long id, HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }
        try {
            contactService.deleteInquiry(id);
            return ResponseEntity.ok(Map.of("message", "Contact inquiry deleted."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        }
    }

    private ResponseEntity<?> checkAdmin(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        Optional<User> currentUserOpt = userService.findById((Long) userIdObj);
        if (currentUserOpt.isEmpty()) {
            session.invalidate();
            return ResponseEntity.status(401).body(Map.of("message", "Session expired. Please log in again."));
        }
        if (!"ADMIN".equalsIgnoreCase(currentUserOpt.get().getRole())) {
            return ResponseEntity.status(403).body(Map.of("message", "Access denied. Admin role required."));
        }
        return null;
    }

    public static class ContactRequest {
        public String name;
        public String email;
        public String subject;
        public String message;
    }

    public static class StatusUpdateRequest {
        public String status;
    }
}
