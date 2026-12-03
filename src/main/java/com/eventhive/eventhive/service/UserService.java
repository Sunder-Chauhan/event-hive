package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    // Register a new user with a hashed password
    public User registerUser(User user) {
        if (user.getFullName() == null || user.getFullName().trim().isEmpty()) {
            throw new RuntimeException("Full name is required.");
        }

        if (user.getEmail() == null || !user.getEmail().contains("@")) {
            throw new RuntimeException("Please enter a valid email address.");
        }

        if (user.getPassword() == null || user.getPassword().length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters long.");
        }

        String normalizedEmail = user.getEmail().trim().toLowerCase();
        Optional<User> existingOpt = userRepository.findByEmail(normalizedEmail);
        if (existingOpt.isPresent()) {
            if (!existingOpt.get().isVerified()) {
                throw new UnverifiedEmailExistsException(
                        "This email is already registered but not verified yet. Please verify your OTP or use a different email."
                );
            }
            throw new RuntimeException("Email is already registered!");
        }

        String role = user.getRole() != null ? user.getRole().trim().toUpperCase() : "";
        if ("STUDENT".equals(role)) {
            if (isBlank(user.getRollNo())) {
                throw new RuntimeException("Roll number is required for student registration.");
            }
            if (isBlank(user.getCourse())) {
                throw new RuntimeException("Course is required for student registration.");
            }
            if (isBlank(user.getBatch())) {
                throw new RuntimeException("Batch is required for student registration.");
            }
            user.setRollNo(user.getRollNo().trim());
            user.setCourse(user.getCourse().trim());
            user.setBatch(user.getBatch().trim());
            user.setClubId(null);
        } else if ("ORGANIZER".equals(role)) {
            String trimmedClubId = user.getClubId() != null ? user.getClubId().trim() : "";
            if (!trimmedClubId.matches("\\d{6}")) {
                throw new RuntimeException("Club ID must be exactly 6 digits (e.g., 104521).");
            }
            user.setClubId(trimmedClubId);
            user.setRollNo(null);
            user.setCourse(null);
            user.setBatch(null);
        }

        user.setFullName(user.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setVerified(false);

        return userRepository.save(user);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static class UnverifiedEmailExistsException extends RuntimeException {
        public UnverifiedEmailExistsException(String message) {
            super(message);
        }
    }

    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return userRepository.findByEmail(email.trim().toLowerCase());
    }

    // Verify user email and password on login
    public User loginUser(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new RuntimeException("Email and password are required.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid password!");
        }

        return user;
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public long countByRole(String role) {
        return userRepository.countByRole(role);
    }

    // Create a local admin account only if configured and not already in MySQL
    public void createAdminIfMissing(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            return;
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        User admin = new User();
        admin.setFullName("Campus Admin");
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole("ADMIN");
        admin.setVerified(true);
        userRepository.save(admin);
    }
}
