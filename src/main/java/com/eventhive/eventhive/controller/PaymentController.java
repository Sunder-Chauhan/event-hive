package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.PaymentService;
import com.eventhive.eventhive.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserService userService;

    public PaymentController(PaymentService paymentService, UserService userService) {
        this.paymentService = paymentService;
        this.userService = userService;
    }

    // Create a Razorpay test order (or simulated local test order) for a paid event
    @PostMapping("/create-order")
    public ResponseEntity<?> createOrder(@RequestBody Map<String, Object> body, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in as a student to pay for an event."));
        }

        Object eventIdObj = body.get("eventId");
        if (eventIdObj == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Event ID is required."));
        }

        Long eventId;
        try {
            eventId = Long.valueOf(String.valueOf(eventIdObj));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid event ID."));
        }

        try {
            return ResponseEntity.ok(paymentService.createOrder(currentUser, eventId));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // Verify a completed test payment before confirming registration
    @PostMapping("/verify")
    public ResponseEntity<?> verifyPayment(@RequestBody Map<String, String> body, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        String orderId = firstNonNull(body.get("razorpayOrderId"), body.get("razorpay_order_id"));
        String paymentId = firstNonNull(body.get("razorpayPaymentId"), body.get("razorpay_payment_id"));
        String signature = firstNonNull(body.get("razorpaySignature"), body.get("razorpay_signature"));

        try {
            return ResponseEntity.ok(paymentService.verifyPayment(currentUser, orderId, paymentId, signature));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // Mark a dismissed or failed test payment without confirming registration
    @PostMapping("/fail")
    public ResponseEntity<?> failPayment(@RequestBody Map<String, String> body, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please log in first."));
        }

        String orderId = firstNonNull(body.get("razorpayOrderId"), body.get("razorpay_order_id"));

        try {
            return ResponseEntity.ok(paymentService.failPayment(currentUser, orderId));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    private String firstNonNull(String primary, String fallback) {
        return primary != null ? primary : fallback;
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
