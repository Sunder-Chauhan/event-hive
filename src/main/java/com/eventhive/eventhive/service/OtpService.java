package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.OtpVerification;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.OtpVerificationRepository;
import com.eventhive.eventhive.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class OtpService {

    public static final int OTP_EXPIRY_MINUTES = 10;
    public static final int MAX_ATTEMPTS = 5;

    private final OtpVerificationRepository otpRepository;
    private final UserRepository userRepository;
    private final Optional<JavaMailSender> mailSender;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:noreply@eventhive.local}")
    private String fromEmail;

    public OtpService(OtpVerificationRepository otpRepository,
                      UserRepository userRepository,
                      Optional<JavaMailSender> mailSender) {
        this.otpRepository = otpRepository;
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.secureRandom = new SecureRandom();
    }

    // Generate a 6-digit OTP, save its BCrypt hash, and deliver via test SMTP or simulated local mode
    public OtpDeliveryResult generateAndDeliverOtp(User user) {
        // Expire any previous unverified OTP so only the latest code works
        Optional<OtpVerification> oldOtpOpt = otpRepository.findTopByUser_IdAndVerifiedAtIsNullOrderByIdDesc(user.getId());
        if (oldOtpOpt.isPresent()) {
            OtpVerification oldOtp = oldOtpOpt.get();
            oldOtp.setExpiresAt(LocalDateTime.now().minusSeconds(1));
            otpRepository.save(oldOtp);
        }

        String rawOtp = String.valueOf(100000 + secureRandom.nextInt(900000));

        OtpVerification record = new OtpVerification();
        record.setUser(user);
        record.setOtpHash(passwordEncoder.encode(rawOtp));
        record.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        record.setAttemptCount(0);
        otpRepository.save(record);

        boolean smtpConfigured = mailSender.isPresent() && mailHost != null && !mailHost.trim().isEmpty();
        if (smtpConfigured) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromEmail);
                message.setTo(user.getEmail());
                message.setSubject("EventHive Email Verification Code");
                message.setText(
                        "Hello " + user.getFullName() + ",\n\n"
                        + "Your EventHive verification code is: " + rawOtp + "\n"
                        + "This code expires in " + OTP_EXPIRY_MINUTES + " minutes.\n"
                );
                mailSender.get().send(message);
                return new OtpDeliveryResult("SMTP_TEST", null);
            } catch (Exception e) {
                throw new IllegalStateException("Unable to send test OTP email. Check SMTP configuration.");
            }
        }

        // No SMTP configured: return demo code in clearly labelled local simulation mode
        return new OtpDeliveryResult("SIMULATED_LOCAL", rawOtp);
    }

    // Check OTP existence, expiry, attempt limit, and BCrypt hash match
    public String verifyOtp(String email, String rawOtp) {
        if (email == null || email.trim().isEmpty() || rawOtp == null || rawOtp.trim().isEmpty()) {
            throw new IllegalArgumentException("Email and OTP code are required.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Account not found."));

        if (user.isVerified()) {
            return "Account is already verified. You can log in.";
        }

        OtpVerification record = otpRepository.findTopByUser_IdAndVerifiedAtIsNullOrderByIdDesc(user.getId())
                .orElseThrow(() -> new IllegalStateException("No pending OTP found. Please request a new code."));

        if (LocalDateTime.now().isAfter(record.getExpiresAt())) {
            throw new IllegalStateException("OTP has expired. Please request a new verification code.");
        }

        if (record.getAttemptCount() >= MAX_ATTEMPTS) {
            throw new IllegalStateException("Maximum OTP attempts reached. Please request a new verification code.");
        }

        if (!passwordEncoder.matches(rawOtp.trim(), record.getOtpHash())) {
            int nextAttempts = record.getAttemptCount() + 1;
            record.setAttemptCount(nextAttempts);
            otpRepository.save(record);

            int remaining = MAX_ATTEMPTS - nextAttempts;
            if (remaining <= 0) {
                throw new IllegalStateException("Invalid OTP. Maximum attempts reached; please request a new code.");
            }
            throw new IllegalStateException("Invalid OTP. " + remaining + " attempt(s) remaining.");
        }

        record.setVerifiedAt(LocalDateTime.now());
        otpRepository.save(record);

        user.setVerified(true);
        userRepository.save(user);

        return "Email verified! You can now log in.";
    }

    public static class OtpDeliveryResult {
        public final String deliveryMode;
        public final String demoOtp;

        public OtpDeliveryResult(String deliveryMode, String demoOtp) {
            this.deliveryMode = deliveryMode;
            this.demoOtp = demoOtp;
        }
    }
}
