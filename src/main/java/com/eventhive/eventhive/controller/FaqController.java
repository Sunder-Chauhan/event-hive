package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.Faq;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.FaqService;
import com.eventhive.eventhive.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/faqs")
public class FaqController {

    private final FaqService faqService;
    private final UserService userService;

    public FaqController(FaqService faqService, UserService userService) {
        this.faqService = faqService;
        this.userService = userService;
    }

    // List stored EventHive FAQs and whether optional Google AI fallback is enabled
    @GetMapping
    public Map<String, Object> listFaqs() {
        return Map.of(
                "aiFallbackEnabled", faqService.isAiFallbackConfigured(),
                "faqs", faqService.getAllFaqs()
        );
    }

    // Match user question against stored MySQL FAQs (or optional AI fallback)
    @PostMapping("/ask")
    public ResponseEntity<?> askFaq(@RequestBody Map<String, String> body) {
        String question = body.get("question");
        try {
            return ResponseEntity.ok(faqService.answerQuestion(question));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // Allow Admin to add a new FAQ entry
    @PostMapping
    public ResponseEntity<?> createFaq(@RequestBody Faq faq, HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }
        try {
            return ResponseEntity.ok(faqService.createFaq(faq));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // Allow Admin to delete an FAQ entry
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFaq(@PathVariable Long id, HttpSession session) {
        ResponseEntity<?> authError = checkAdmin(session);
        if (authError != null) {
            return authError;
        }
        try {
            faqService.deleteFaq(id);
            return ResponseEntity.ok(Map.of("message", "FAQ removed."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        }
    }

    private ResponseEntity<?> checkAdmin(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        Optional<User> userOpt = userService.findById((Long) userIdObj);
        if (userOpt.isEmpty()) {
            session.invalidate();
            return ResponseEntity.status(401).body(Map.of("message", "Session expired. Please log in again."));
        }
        if (!"ADMIN".equalsIgnoreCase(userOpt.get().getRole())) {
            return ResponseEntity.status(403).body(Map.of("message", "Admin role required."));
        }
        return null;
    }
}
