package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.Payment;
import com.eventhive.eventhive.entity.Registration;
import com.eventhive.eventhive.entity.Ticket;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.EventRepository;
import com.eventhive.eventhive.repository.PaymentRepository;
import com.eventhive.eventhive.repository.RegistrationRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final TicketService ticketService;
    private final NotificationService notificationService;
    private final TransactionTemplate transactionTemplate;

    @Value("${razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${razorpay.key-secret:}")
    private String razorpayKeySecret;

    public PaymentService(PaymentRepository paymentRepository,
                          RegistrationRepository registrationRepository,
                          EventRepository eventRepository,
                          TicketService ticketService,
                          NotificationService notificationService,
                          PlatformTransactionManager transactionManager) {
        this.paymentRepository = paymentRepository;
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.ticketService = ticketService;
        this.notificationService = notificationService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public boolean isRazorpayTestConfigured() {
        return razorpayKeyId != null && !razorpayKeyId.trim().isEmpty()
                && razorpayKeySecret != null && !razorpayKeySecret.trim().isEmpty();
    }

    private void blockLiveKeys() {
        if (razorpayKeyId != null && razorpayKeyId.trim().startsWith("rzp_live_")) {
            throw new IllegalStateException("Live Razorpay keys are blocked in this project. Use rzp_test_ keys only.");
        }
    }

    // Create a Razorpay Test Order (or Simulated Local order when keys are unset)
    @Transactional
    public Map<String, Object> createOrder(User student, Long eventId) {
        if (!"STUDENT".equalsIgnoreCase(student.getRole())) {
            throw new SecurityException("Only student accounts can register and pay for events.");
        }

        blockLiveKeys();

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

        if (!event.isPaid() || event.getFee() == null || event.getFee().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("This is a free event. Use standard registration instead.");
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

        Registration registration = existingOpt.orElseGet(Registration::new);
        registration.setStudent(student);
        registration.setEvent(event);
        registration.setStatus("PENDING_PAYMENT");
        registration.setRegistrationDate(LocalDateTime.now());
        registration = registrationRepository.save(registration);

        long amountInPaise = event.getFee()
                .multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();

        Payment payment = new Payment();
        payment.setRegistration(registration);
        payment.setAmount(event.getFee());
        payment.setStatus("CREATED");

        String mode;
        String orderId;
        String keyIdForBrowser = null;
        String message;

        if (isRazorpayTestConfigured()) {
            try {
                RazorpayClient client = new RazorpayClient(razorpayKeyId.trim(), razorpayKeySecret.trim());
                JSONObject orderRequest = new JSONObject();
                orderRequest.put("amount", amountInPaise);
                orderRequest.put("currency", "INR");
                orderRequest.put("receipt", "eh_reg_" + registration.getId() + "_" + System.currentTimeMillis());

                Order order = client.orders.create(orderRequest);
                orderId = order.get("id");
                mode = "RAZORPAY_TEST";
                keyIdForBrowser = razorpayKeyId.trim();
                message = "Razorpay test order created.";
            } catch (RazorpayException e) {
                throw new IllegalStateException("Unable to create Razorpay test order: " + e.getMessage());
            }
        } else {
            orderId = "order_sim_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            mode = "SIMULATED_LOCAL";
            message = "Simulated local test order created (Razorpay test keys are not configured).";
        }

        payment.setProviderOrderId(orderId);
        payment.setPaymentMode(mode);
        paymentRepository.save(payment);

        Map<String, Object> result = new HashMap<>();
        result.put("mode", mode);
        result.put("keyId", keyIdForBrowser);
        result.put("providerOrderId", orderId);
        result.put("amount", event.getFee());
        result.put("amountInPaise", amountInPaise);
        result.put("currency", "INR");
        result.put("registrationId", registration.getId());
        result.put("eventId", event.getId());
        result.put("eventName", event.getEventName());
        result.put("studentName", student.getFullName());
        result.put("studentEmail", student.getEmail());
        result.put("message", message);
        return result;
    }

    // Verify payment signature/status on the backend before confirming registration
    public Map<String, Object> verifyPayment(User student,
                                             String orderId,
                                             String paymentId,
                                             String signature) {
        if (!"STUDENT".equalsIgnoreCase(student.getRole())) {
            throw new SecurityException("Only student accounts can verify event payments.");
        }
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Order ID is required.");
        }

        Payment payment = paymentRepository.findByProviderOrderId(orderId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Payment order not found."));

        Registration registration = payment.getRegistration();
        if (!registration.getStudent().getId().equals(student.getId())) {
            throw new SecurityException("You can only verify your own payment orders.");
        }

        if ("SUCCESS".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalStateException("This payment order has already been verified.");
        }
        if ("FAILED".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalStateException("This payment order has failed. Please start a new test payment.");
        }

        String resolvedPaymentId;
        if ("RAZORPAY_TEST".equalsIgnoreCase(payment.getPaymentMode())) {
            blockLiveKeys();
            if (!isRazorpayTestConfigured()) {
                throw new IllegalStateException("Razorpay test keys are not configured to verify this order.");
            }
            if (paymentId == null || paymentId.trim().isEmpty()
                    || signature == null || signature.trim().isEmpty()) {
                markPaymentFailed(payment, paymentId);
                throw new IllegalArgumentException("Payment ID and signature are required for Razorpay verification.");
            }

            boolean validSignature = verifyRazorpaySignature(
                    orderId.trim(),
                    paymentId.trim(),
                    signature.trim(),
                    razorpayKeySecret.trim()
            );
            if (!validSignature) {
                markPaymentFailed(payment, paymentId.trim());
                throw new IllegalArgumentException("Invalid Razorpay payment signature. Registration was not confirmed.");
            }
            resolvedPaymentId = paymentId.trim();
        } else {
            if (!"SIMULATED_LOCAL".equals(signature != null ? signature.trim() : "")) {
                markPaymentFailed(payment, paymentId);
                throw new IllegalArgumentException("Invalid simulated payment confirmation token.");
            }
            resolvedPaymentId = (paymentId != null && !paymentId.trim().isEmpty())
                    ? paymentId.trim()
                    : "pay_sim_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        }

        return transactionTemplate.execute(status -> {
            Event lockedEvent = eventRepository.findByIdForUpdate(registration.getEvent().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Event not found."));

            if (lockedEvent.getEndDateTime() != null && LocalDateTime.now().isAfter(lockedEvent.getEndDateTime())) {
                throw new IllegalStateException("This event has already ended.");
            }

            Registration lockedReg = registrationRepository.findById(registration.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Registration not found."));
            if ("CONFIRMED".equalsIgnoreCase(lockedReg.getStatus())) {
                throw new IllegalStateException("You are already registered for this event.");
            }

            long confirmedCount = registrationRepository.countByEvent_IdAndStatusIgnoreCase(
                    lockedEvent.getId(),
                    "CONFIRMED"
            );
            if (lockedEvent.getCapacity() != null && confirmedCount >= lockedEvent.getCapacity()) {
                throw new IllegalStateException("All seats for this event were filled before payment completed.");
            }

            Payment lockedPayment = paymentRepository.findById(payment.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Payment record not found."));
            lockedPayment.setProviderPaymentId(resolvedPaymentId);
            lockedPayment.setStatus("SUCCESS");
            paymentRepository.save(lockedPayment);

            lockedReg.setStatus("CONFIRMED");
            lockedReg.setRegistrationDate(LocalDateTime.now());
            registrationRepository.save(lockedReg);

            Ticket issuedTicket = ticketService.issueTicketForRegistration(lockedReg);
            notificationService.notifyUser(
                    lockedReg.getStudent(),
                    "PAYMENT",
                    "Test payment verified (" + lockedPayment.getPaymentMode() + ") for '"
                            + lockedEvent.getEventName() + "'. Ticket: " + issuedTicket.getTicketCode() + "."
            );
            notificationService.notifyUser(
                    lockedEvent.getOrganizer(),
                    "REGISTRATION",
                    lockedReg.getStudent().getFullName() + " completed test payment and joined '"
                            + lockedEvent.getEventName() + "'."
            );

            Map<String, Object> result = new HashMap<>();
            result.put("message", "Test payment verified and registration confirmed!");
            result.put("registrationId", lockedReg.getId());
            result.put("registrationStatus", lockedReg.getStatus());
            result.put("paymentStatus", lockedPayment.getStatus());
            result.put("paymentMode", lockedPayment.getPaymentMode());
            result.put("providerOrderId", lockedPayment.getProviderOrderId());
            result.put("providerPaymentId", lockedPayment.getProviderPaymentId());
            result.put("ticketCode", issuedTicket.getTicketCode());
            result.put("ticketStatus", issuedTicket.getStatus());
            result.put("eventId", lockedEvent.getId());
            return result;
        });
    }

    // Record a failed or dismissed test checkout without confirming the seat
    public Map<String, Object> failPayment(User student, String orderId) {
        if (!"STUDENT".equalsIgnoreCase(student.getRole())) {
            throw new SecurityException("Only student accounts can update payment attempts.");
        }
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Order ID is required.");
        }

        Payment payment = paymentRepository.findByProviderOrderId(orderId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Payment order not found."));

        Registration registration = payment.getRegistration();
        if (!registration.getStudent().getId().equals(student.getId())) {
            throw new SecurityException("You can only update your own payment orders.");
        }

        if ("SUCCESS".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalStateException("Completed payments cannot be marked as failed.");
        }

        payment.setStatus("FAILED");
        paymentRepository.save(payment);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "Test payment marked as failed. Your registration is not confirmed.");
        result.put("providerOrderId", payment.getProviderOrderId());
        result.put("paymentStatus", payment.getStatus());
        result.put("registrationStatus", registration.getStatus());
        return result;
    }

    public Optional<Payment> getLatestPaymentForRegistration(Long registrationId) {
        return paymentRepository.findTopByRegistration_IdOrderByIdDesc(registrationId);
    }

    // Package-private for unit testing with synthetic test secrets
    boolean verifyRazorpaySignature(String orderId, String paymentId, String signature, String secret) {
        try {
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", orderId);
            options.put("razorpay_payment_id", paymentId);
            options.put("razorpay_signature", signature);
            return Utils.verifyPaymentSignature(options, secret);
        } catch (RazorpayException e) {
            return false;
        }
    }

    private void markPaymentFailed(Payment payment, String paymentId) {
        if (paymentId != null && !paymentId.trim().isEmpty()) {
            payment.setProviderPaymentId(paymentId.trim());
        }
        payment.setStatus("FAILED");
        paymentRepository.save(payment);
    }
}
