package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.OtpService;
import com.eventhive.eventhive.service.UserService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/otp")
public class OtpController {

    private final OtpService otpService;
    private final UserService userService;

    public OtpController(OtpService otpService, UserService userService) {
        this.otpService = otpService;
        this.userService = userService;
    }

    // Verify a submitted OTP code for an unverified account
    @PostMapping("/verify")
    public ResponseEntity<?> verifyOtp(@RequestBody VerifyRequest request) {
        try {
            String message = otpService.verifyOtp(request.email, request.otp);
            return ResponseEntity.ok(Map.of("message", message));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // Generate and deliver a fresh OTP code for an unverified account
    @PostMapping("/resend")
    public ResponseEntity<?> resendOtp(@RequestBody ResendRequest request) {
        if (request.email == null || request.email.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required."));
        }

        Optional<User> userOpt = userService.findByEmail(request.email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("message", "Account not found."));
        }

        User user = userOpt.get();
        if (user.isVerified()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Account is already verified. Please log in."));
        }

        try {
            OtpService.OtpDeliveryResult result = otpService.generateAndDeliverOtp(user);
            Map<String, Object> body = new HashMap<>();
            body.put("deliveryMode", result.deliveryMode);
            if ("SMTP_TEST".equals(result.deliveryMode)) {
                body.put("message", "A new verification code was sent to your email (Test SMTP).");
            } else {
                body.put("message", "Simulated Local OTP Mode: generated a new verification code.");
                body.put("demoOtp", result.demoOtp);
            }
            return ResponseEntity.ok(body);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(500).body(Map.of("message", e.getMessage()));
        }
    }

    public static class VerifyRequest {
        public String email;
        public String otp;
    }

    public static class ResendRequest {
        public String email;
    }
}
