package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.repository.EventRepository;
import com.eventhive.eventhive.repository.PaymentRepository;
import com.eventhive.eventhive.repository.RegistrationRepository;
import com.eventhive.eventhive.repository.TicketRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final PaymentRepository paymentRepository;
    private final TicketRepository ticketRepository;
    private final GalleryService galleryService;

    public EventService(EventRepository eventRepository,
                        RegistrationRepository registrationRepository,
                        PaymentRepository paymentRepository,
                        TicketRepository ticketRepository,
                        GalleryService galleryService) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.paymentRepository = paymentRepository;
        this.ticketRepository = ticketRepository;
        this.galleryService = galleryService;
    }

    // Return approved events for public student browsing
    public List<Event> getApprovedEvents() {
        return attachSeatCounts(eventRepository.findByApprovalStatusIgnoreCaseOrderByStartDateTimeAsc("APPROVED"));
    }

    // Return all events for admin review
    public List<Event> getAllEvents() {
        return attachSeatCounts(eventRepository.findAllByOrderByCreatedAtDesc());
    }

    // Return events created by a specific organizer
    public List<Event> getEventsByOrganizer(Long organizerId) {
        return attachSeatCounts(eventRepository.findByOrganizer_IdOrderByCreatedAtDesc(organizerId));
    }

    public long countPendingApprovals() {
        return eventRepository.countByApprovalStatusIgnoreCase("PENDING");
    }

    public Optional<Event> getEventById(Long id) {
        Optional<Event> eventOpt = eventRepository.findById(id);
        eventOpt.ifPresent(this::attachSeatCount);
        return eventOpt;
    }

    private List<Event> attachSeatCounts(List<Event> events) {
        for (Event event : events) {
            attachSeatCount(event);
        }
        return events;
    }

    private void attachSeatCount(Event event) {
        long confirmed = registrationRepository.countByEvent_IdAndStatusIgnoreCase(event.getId(), "CONFIRMED");
        event.setRegisteredCount((int) confirmed);
    }

    // Validate required event fields, dates, capacity, and fee
    public void validateEvent(Event event) {
        if (isBlank(event.getEventName())) {
            throw new RuntimeException("Event title is required.");
        }
        if (isBlank(event.getDescription())) {
            throw new RuntimeException("Event description is required.");
        }
        if (isBlank(event.getCategory())) {
            throw new RuntimeException("Event category is required.");
        }
        if (isBlank(event.getVenue())) {
            throw new RuntimeException("Event venue is required.");
        }
        if (event.getStartDateTime() == null || event.getEndDateTime() == null) {
            throw new RuntimeException("Start and end date/time are required.");
        }
        if (!event.getEndDateTime().isAfter(event.getStartDateTime())) {
            throw new RuntimeException("End date/time must be after start date/time.");
        }
        if (event.getRegistrationDeadline() == null) {
            throw new RuntimeException("Registration deadline is required.");
        }
        if (event.getRegistrationDeadline().isAfter(event.getStartDateTime())) {
            throw new RuntimeException("Registration deadline cannot be after the event start time.");
        }
        if (event.getCapacity() == null || event.getCapacity() < 1) {
            throw new RuntimeException("Event capacity must be at least 1.");
        }

        if (event.isPaid()) {
            if (event.getFee() == null || event.getFee().compareTo(BigDecimal.ZERO) <= 0) {
                throw new RuntimeException("Paid events must have a fee greater than 0.");
            }
        } else {
            event.setFee(BigDecimal.ZERO);
        }

        event.setEventName(event.getEventName().trim());
        event.setDescription(event.getDescription().trim());
        event.setCategory(event.getCategory().trim());
        event.setVenue(event.getVenue().trim());
    }

    public Event saveEvent(Event event) {
        Event saved = eventRepository.save(event);
        attachSeatCount(saved);
        return saved;
    }

    // Prevent deleting events that have active student registrations
    @Transactional
    public void deleteEvent(Long id) {
        long confirmedCount = registrationRepository.countByEvent_IdAndStatusIgnoreCase(id, "CONFIRMED");
        if (confirmedCount > 0) {
            throw new IllegalStateException("Cannot delete this event while students have confirmed registrations.");
        }
        ticketRepository.deleteByRegistration_Event_Id(id);
        paymentRepository.deleteByRegistration_Event_Id(id);
        registrationRepository.deleteByEvent_Id(id);
        galleryService.deleteGalleryItemsForEvent(id);
        eventRepository.deleteById(id);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
