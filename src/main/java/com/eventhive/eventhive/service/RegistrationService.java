package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.Registration;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.EventRepository;
import com.eventhive.eventhive.repository.RegistrationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final TicketService ticketService;
    private final NotificationService notificationService;

    public RegistrationService(RegistrationRepository registrationRepository,
                               EventRepository eventRepository,
                               TicketService ticketService,
                               NotificationService notificationService) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.ticketService = ticketService;
        this.notificationService = notificationService;
    }

    // Register a student after checking approval, deadline, paid status, duplicates, and seats
    @Transactional
    public Registration registerStudent(User student, Long eventId) {
        if (!"STUDENT".equalsIgnoreCase(student.getRole())) {
            throw new SecurityException("Only student accounts can register for events.");
        }

        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found."));

        if (!"APPROVED".equalsIgnoreCase(event.getApprovalStatus())) {
            throw new IllegalStateException("This event is not open for registration.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (event.getEndDateTime() != null && now.isAfter(event.getEndDateTime())) {
            throw new IllegalStateException("This event has already ended.");
        }

        if (event.getRegistrationDeadline() != null && now.isAfter(event.getRegistrationDeadline())) {
            throw new IllegalStateException("Registration deadline has passed.");
        }

        if (event.isPaid()) {
            throw new IllegalStateException("This is a paid event. Use test payment checkout to confirm registration.");
        }

        Optional<Registration> existingOpt = registrationRepository.findByStudent_IdAndEvent_Id(
                student.getId(),
                eventId
        );

        if (existingOpt.isPresent() && "CONFIRMED".equalsIgnoreCase(existingOpt.get().getStatus())) {
            throw new IllegalStateException("You are already registered for this event.");
        }

        long confirmedCount = registrationRepository.countByEvent_IdAndStatusIgnoreCase(eventId, "CONFIRMED");
        if (event.getCapacity() != null && confirmedCount >= event.getCapacity()) {
            throw new IllegalStateException("This event is already full.");
        }

        // Reuse a previously cancelled row so the unique (student_id, event_id) constraint stays valid
        Registration registration = existingOpt.orElseGet(Registration::new);
        registration.setStudent(student);
        registration.setEvent(event);
        registration.setStatus("CONFIRMED");
        registration.setRegistrationDate(LocalDateTime.now());

        Registration saved = registrationRepository.save(registration);
        ticketService.issueTicketForRegistration(saved);
        notificationService.notifyUser(
                student,
                "REGISTRATION",
                "Registration confirmed for '" + event.getEventName() + "'. Your QR ticket is ready."
        );
        notificationService.notifyUser(
                event.getOrganizer(),
                "REGISTRATION",
                student.getFullName() + " registered for your event '" + event.getEventName() + "'."
        );
        return saved;
    }

    // Cancel a student's own registration before the event starts
    @Transactional
    public Registration cancelRegistration(User student, Long registrationId) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Registration not found."));

        if (!registration.getStudent().getId().equals(student.getId())) {
            throw new SecurityException("You can only cancel your own registrations.");
        }

        if ("CANCELLED".equalsIgnoreCase(registration.getStatus())) {
            throw new IllegalStateException("This registration is already cancelled.");
        }

        Event event = registration.getEvent();
        if ("CONFIRMED".equalsIgnoreCase(registration.getStatus())
                && event.getStartDateTime() != null
                && !LocalDateTime.now().isBefore(event.getStartDateTime())) {
            throw new IllegalStateException("Cannot cancel registration after the event has started.");
        }

        ticketService.deleteUnusedTicketForRegistration(registration.getId());
        registration.setStatus("CANCELLED");
        Registration cancelled = registrationRepository.save(registration);
        notificationService.notifyUser(
                student,
                "REGISTRATION",
                "Your registration for '" + event.getEventName() + "' was cancelled."
        );
        return cancelled;
    }

    public List<Registration> getStudentRegistrations(Long studentId) {
        return registrationRepository.findByStudent_IdOrderByRegistrationDateDesc(studentId);
    }

    public List<Registration> getEventParticipants(Long eventId) {
        return registrationRepository.findByEvent_IdOrderByRegistrationDateDesc(eventId);
    }
}
