package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.ContactMessage;
import com.eventhive.eventhive.repository.ContactMessageRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ContactService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final ContactMessageRepository contactMessageRepository;
    private final NotificationService notificationService;
    private final Optional<JavaMailSender> mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:noreply@eventhive.local}")
    private String fromEmail;

    @Value("${app.contact.email:eventhive@mycollege.ac.in}")
    private String contactInboxEmail;

    public ContactService(ContactMessageRepository contactMessageRepository,
                          NotificationService notificationService,
                          Optional<JavaMailSender> mailSender) {
        this.contactMessageRepository = contactMessageRepository;
        this.notificationService = notificationService;
        this.mailSender = mailSender;
    }

    /** Validate, store, and notify admins about a contact form submission. */
    public ContactMessage submitInquiry(String rawName, String rawEmail, String rawSubject, String rawMessage) {
        String name = trimToNull(rawName);
        String email = trimToNull(rawEmail);
        String subject = trimToNull(rawSubject);
        String message = trimToNull(rawMessage);

        if (name == null) {
            throw new IllegalArgumentException("Please enter your name.");
        }
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (subject == null) {
            throw new IllegalArgumentException("Please enter a subject.");
        }
        if (message == null) {
            throw new IllegalArgumentException("Please enter your message.");
        }

        ContactMessage entry = new ContactMessage();
        entry.setName(limitLength(name, 120));
        entry.setEmail(limitLength(email.toLowerCase(), 180));
        entry.setSubject(limitLength(subject, 180));
        entry.setMessage(limitLength(message, 2000));
        entry.setStatus("NEW");

        ContactMessage saved = contactMessageRepository.save(entry);
        notificationService.notifyAdmins(
                "CONTACT_INQUIRY",
                "Contact message from " + saved.getName() + " (" + saved.getEmail() + "): " + saved.getSubject()
        );
        sendOptionalSmtpCopy(saved);
        return saved;
    }

    public List<ContactMessage> getAllInquiries() {
        return contactMessageRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    public ContactMessage updateStatus(Long id, String rawStatus) {
        ContactMessage existing = contactMessageRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Contact message not found."));
        String nextStatus = rawStatus == null ? "" : rawStatus.trim().toUpperCase();
        if (!"NEW".equals(nextStatus) && !"RESOLVED".equals(nextStatus)) {
            throw new IllegalArgumentException("Status must be NEW or RESOLVED.");
        }
        existing.setStatus(nextStatus);
        return contactMessageRepository.save(existing);
    }

    public void deleteInquiry(Long id) {
        if (!contactMessageRepository.existsById(id)) {
            throw new IllegalArgumentException("Contact message not found.");
        }
        contactMessageRepository.deleteById(id);
    }

    public String getContactInboxEmail() {
        return contactInboxEmail;
    }

    private void sendOptionalSmtpCopy(ContactMessage saved) {
        boolean smtpConfigured = mailSender.isPresent() && mailHost != null && !mailHost.trim().isEmpty();
        if (!smtpConfigured) {
            return;
        }
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(fromEmail);
            mail.setTo(contactInboxEmail);
            mail.setReplyTo(saved.getEmail());
            mail.setSubject("[EventHive Contact] " + saved.getSubject());
            mail.setText(
                    "From: " + saved.getName() + " <" + saved.getEmail() + ">\n\n"
                    + saved.getMessage()
            );
            mailSender.get().send(mail);
        } catch (Exception ignored) {
            // MySQL inquiry record + admin notification already saved
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String limitLength(String value, int maxLen) {
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
