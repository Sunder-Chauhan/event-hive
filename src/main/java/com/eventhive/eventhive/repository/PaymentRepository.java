package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByProviderOrderId(String providerOrderId);

    Optional<Payment> findTopByRegistration_IdOrderByIdDesc(Long registrationId);

    void deleteByRegistration_Event_Id(Long eventId);
}
