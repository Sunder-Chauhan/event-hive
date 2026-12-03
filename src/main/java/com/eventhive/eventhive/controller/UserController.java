
package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.UserService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Register a new user
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody User user) {

        try {
            Set<String> allowedRoles =
                    Set.of("STUDENT", "ORGANIZER");

            if (user.getRole() == null ||
                !allowedRoles.contains(user.getRole().toUpperCase())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid role"));
            }

            user.setRole(user.getRole().toUpperCase());

            User savedUser = userService.registerUser(user);

            return ResponseEntity.ok(Map.of(
                    "message", "Registration successful!",
                    "id", savedUser.getId(),
                    "fullName", savedUser.getFullName(),
                    "email", savedUser.getEmail(),
                    "role", savedUser.getRole()
            ));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Login an existing user
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(
            @RequestBody LoginRequest request) {

        try {
            User user = userService.loginUser(
                    request.email,
                    request.password
            );

            return ResponseEntity.ok(Map.of(
                    "message", "Login successful!",
                    "id", user.getId(),
                    "fullName", user.getFullName(),
                    "email", user.getEmail(),
                    "role", user.getRole()
            ));

        } catch (RuntimeException e) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Invalid email or password"));
        }
    }

    // Login request data
    public static class LoginRequest {
        public String email;
        public String password;
    }
}
