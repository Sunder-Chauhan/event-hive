package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.Registration;
import com.eventhive.eventhive.entity.Ticket;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.RegistrationRepository;
import com.eventhive.eventhive.repository.TicketRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class TicketService {

    private static final DateTimeFormatter CHECKIN_TIME_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final TicketRepository ticketRepository;
    private final RegistrationRepository registrationRepository;
    private final NotificationService notificationService;

    public TicketService(TicketRepository ticketRepository,
                         RegistrationRepository registrationRepository,
                         NotificationService notificationService) {
        this.ticketRepository = ticketRepository;
        this.registrationRepository = registrationRepository;
        this.notificationService = notificationService;
    }

    // Issue a unique random ticket code once a registration is confirmed
    public Ticket issueTicketForRegistration(Registration registration) {
        if (registration == null || !"CONFIRMED".equalsIgnoreCase(registration.getStatus())) {
            throw new IllegalStateException("Tickets can only be issued for confirmed registrations.");
        }

        Optional<Ticket> existingOpt = ticketRepository.findByRegistration_Id(registration.getId());
        if (existingOpt.isPresent()) {
            return existingOpt.get();
        }

        String randomToken = "EH-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        Ticket ticket = new Ticket();
        ticket.setRegistration(registration);
        ticket.setTicketCode(randomToken);
        ticket.setStatus("ISSUED");
        return ticketRepository.save(ticket);
    }

    // Return ticket for a confirmed registration (issuing if needed)
    public Optional<Ticket> getOrIssueTicketForConfirmed(Registration registration) {
        if (registration == null || !"CONFIRMED".equalsIgnoreCase(registration.getStatus())) {
            return Optional.empty();
        }
        return Optional.of(issueTicketForRegistration(registration));
    }

    public Optional<Ticket> findByRegistrationId(Long registrationId) {
        return ticketRepository.findByRegistration_Id(registrationId);
    }

    public void deleteUnusedTicketForRegistration(Long registrationId) {
        Optional<Ticket> ticketOpt = ticketRepository.findByRegistration_Id(registrationId);
        if (ticketOpt.isPresent()) {
            Ticket ticket = ticketOpt.get();
            if ("CHECKED_IN".equalsIgnoreCase(ticket.getStatus())) {
                throw new IllegalStateException("Cannot cancel registration after check-in.");
            }
            ticketRepository.deleteByRegistration_Id(registrationId);
        }
    }

    // Generate a PNG QR code encoding only the random ticket code
    public byte[] generateQrPng(User currentUser, Long registrationId) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Registration not found."));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUser.getRole());
        boolean isOwner = registration.getStudent().getId().equals(currentUser.getId());
        if (!isAdmin && !isOwner) {
            throw new SecurityException("You can only view your own event tickets.");
        }

        if (!"CONFIRMED".equalsIgnoreCase(registration.getStatus())) {
            throw new IllegalStateException("QR ticket is available only for confirmed registrations.");
        }

        Ticket ticket = issueTicketForRegistration(registration);

        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 2);

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(ticket.getTicketCode(), BarcodeFormat.QR_CODE, 260, 260, hints);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", outputStream);
            return outputStream.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Unable to generate QR ticket image.");
        }
    }

    // Validate scanned/entered ticket code and mark attendance once
    @Transactional
    public Map<String, Object> checkInTicket(User admin, String rawTicketCode, Long expectedEventId) {
        if (!"ADMIN".equalsIgnoreCase(admin.getRole())) {
            throw new SecurityException("Only admin accounts can scan and check in tickets.");
        }

        if (rawTicketCode == null || rawTicketCode.trim().isEmpty()) {
            return buildCheckInResult(400, "INVALID", "Please enter or scan a ticket code.", null, null, null);
        }

        String normalizedCode = rawTicketCode.trim().toUpperCase();
        Optional<Ticket> ticketOpt = ticketRepository.findByTicketCodeForUpdate(normalizedCode);
        if (ticketOpt.isEmpty()) {
            return buildCheckInResult(404, "INVALID", "Invalid Ticket: no matching ticket code was found.", normalizedCode, null, null);
        }

        Ticket ticket = ticketOpt.get();
        Registration registration = ticket.getRegistration();
        Event event = registration.getEvent();
        User student = registration.getStudent();

        if (!"CONFIRMED".equalsIgnoreCase(registration.getStatus())
                || !"APPROVED".equalsIgnoreCase(event.getApprovalStatus())) {
            return buildCheckInResult(400, "INVALID", "Invalid Ticket: this registration or event is not active.", normalizedCode, student, event);
        }

        if (expectedEventId != null && !event.getId().equals(expectedEventId)) {
            return buildCheckInResult(
                    400,
                    "WRONG_EVENT",
                    "Wrong Event: this ticket is valid for \"" + event.getEventName() + "\", not the selected event.",
                    normalizedCode,
                    student,
                    event
            );
        }

        if ("CHECKED_IN".equalsIgnoreCase(ticket.getStatus())) {
            String timeText = ticket.getCheckedInAt() != null
                    ? ticket.getCheckedInAt().format(CHECKIN_TIME_FORMAT)
                    : "an earlier scan";
            Map<String, Object> conflict = buildCheckInResult(
                    409,
                    "ALREADY_CHECKED_IN",
                    "Already Checked In at " + timeText + ".",
                    normalizedCode,
                    student,
                    event
            );
            conflict.put("ticketStatus", ticket.getStatus());
            conflict.put("checkedInAt", ticket.getCheckedInAt());
            return conflict;
        }

        ticket.setStatus("CHECKED_IN");
        ticket.setCheckedInAt(LocalDateTime.now());
        ticketRepository.save(ticket);

        notificationService.notifyUser(
                student,
                "TICKET_CHECKIN",
                "Checked in at entry for '" + event.getEventName() + "' (Ticket: " + normalizedCode + ")."
        );

        Map<String, Object> validResult = buildCheckInResult(
                200,
                "VALID",
                "Valid Ticket: Check-in confirmed for " + student.getFullName() + ".",
                normalizedCode,
                student,
                event
        );
        validResult.put("ticketStatus", ticket.getStatus());
        validResult.put("checkedInAt", ticket.getCheckedInAt());
        validResult.put("confirmedCount", registrationRepository.countByEvent_IdAndStatusIgnoreCase(event.getId(), "CONFIRMED"));
        validResult.put("checkedInCount", ticketRepository.countByRegistration_Event_IdAndStatusIgnoreCase(event.getId(), "CHECKED_IN"));
        return validResult;
    }

    public Map<String, Object> getEventCheckInSummary(Long eventId) {
        Map<String, Object> summary = new HashMap<>();
        summary.put("eventId", eventId);
        summary.put("confirmedCount", registrationRepository.countByEvent_IdAndStatusIgnoreCase(eventId, "CONFIRMED"));
        summary.put("checkedInCount", ticketRepository.countByRegistration_Event_IdAndStatusIgnoreCase(eventId, "CHECKED_IN"));
        return summary;
    }

    private Map<String, Object> buildCheckInResult(int httpStatus,
                                                     String resultStatus,
                                                     String message,
                                                     String ticketCode,
                                                     User student,
                                                     Event event) {
        Map<String, Object> map = new HashMap<>();
        map.put("httpStatus", httpStatus);
        map.put("resultStatus", resultStatus);
        map.put("message", message);
        map.put("ticketCode", ticketCode);
        if (student != null) {
            map.put("studentName", student.getFullName());
            map.put("studentEmail", student.getEmail());
        }
        if (event != null) {
            map.put("eventId", event.getId());
            map.put("eventName", event.getEventName());
        }
        return map;
    }
}
