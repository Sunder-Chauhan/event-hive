package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.OtpService;
import com.eventhive.eventhive.service.UserService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final OtpService otpService;

    public UserController(UserService userService, OtpService otpService) {
        this.userService = userService;
        this.otpService = otpService;
    }

    // Register a new student or organizer account and send verification OTP
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody RegisterRequest request) {
        try {
            String rawRole = request.role != null ? request.role.trim().toUpperCase() : "";
            if ("CLUB".equals(rawRole)) {
                rawRole = "ORGANIZER";
            }
            Set<String> allowedRoles = Set.of("STUDENT", "ORGANIZER");
            if (!allowedRoles.contains(rawRole)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Please choose Student or Club Organizer role."));
            }

            User user = new User();
            user.setFullName(request.fullName);
            user.setEmail(request.email);
            user.setPassword(request.password);
            user.setRole(rawRole);
            user.setRollNo(request.rollNo);
            user.setCourse(request.course);
            user.setBatch(request.batch);
            user.setClubId(request.clubId);

            User savedUser = userService.registerUser(user);
            OtpService.OtpDeliveryResult otpResult = otpService.generateAndDeliverOtp(savedUser);

            Map<String, Object> body = new HashMap<>();
            body.put("message", "Registration successful! Please verify your OTP to activate your account.");
            body.put("id", savedUser.getId());
            body.put("fullName", savedUser.getFullName());
            body.put("email", savedUser.getEmail());
            body.put("role", savedUser.getRole());
            body.put("rollNo", savedUser.getRollNo());
            body.put("course", savedUser.getCourse());
            body.put("batch", savedUser.getBatch());
            body.put("clubId", savedUser.getClubId());
            body.put("requiresVerification", true);
            body.put("deliveryMode", otpResult.deliveryMode);
            if ("SIMULATED_LOCAL".equals(otpResult.deliveryMode)) {
                body.put("demoOtp", otpResult.demoOtp);
            }

            return ResponseEntity.ok(body);
        } catch (UserService.UnverifiedEmailExistsException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", e.getMessage(),
                    "requiresVerification", true,
                    "email", request.email != null ? request.email.trim().toLowerCase() : ""
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Log in a verified user and save their session on the server
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody LoginRequest request, HttpSession session) {
        try {
            User user = userService.loginUser(request.email, request.password);

            if (!user.isVerified()) {
                return ResponseEntity.status(403).body(Map.of(
                        "message", "Please verify your email OTP before logging in.",
                        "requiresVerification", true,
                        "email", user.getEmail()
                ));
            }

            session.setAttribute("userId", user.getId());
            session.setAttribute("userRole", user.getRole());

            Map<String, Object> body = new HashMap<>();
            body.put("message", "Login successful!");
            body.put("id", user.getId());
            body.put("fullName", user.getFullName());
            body.put("email", user.getEmail());
            body.put("role", user.getRole());
            body.put("rollNo", user.getRollNo());
            body.put("course", user.getCourse());
            body.put("batch", user.getBatch());
            body.put("clubId", user.getClubId());
            return ResponseEntity.ok(body);
        } catch (RuntimeException e) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Invalid email or password"));
        }
    }

    // Return the currently logged-in user from the server session
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Not logged in"));
        }

        Optional<User> userOpt = userService.findById((Long) userIdObj);
        if (userOpt.isEmpty()) {
            session.invalidate();
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Session expired. Please log in again."));
        }

        User user = userOpt.get();
        Map<String, Object> body = new HashMap<>();
        body.put("id", user.getId());
        body.put("fullName", user.getFullName());
        body.put("email", user.getEmail());
        body.put("role", user.getRole());
        body.put("verified", user.isVerified());
        body.put("rollNo", user.getRollNo());
        body.put("course", user.getCourse());
        body.put("batch", user.getBatch());
        body.put("clubId", user.getClubId());
        return ResponseEntity.ok(body);
    }

    // Log out and clear the server session
    @PostMapping("/logout")
    public ResponseEntity<?> logoutUser(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Logged out successfully."));
    }

    public static class RegisterRequest {
        public String fullName;
        public String email;
        public String password;
        public String role;
        public String rollNo;
        public String course;
        public String batch;
        public String clubId;
    }

    public static class LoginRequest {
        public String email;
        public String password;
    }
}
