package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.Ticket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByRegistration_Id(Long registrationId);

    Optional<Ticket> findByTicketCode(String ticketCode);

    // Lock ticket row during gate scan so one ticket cannot check in twice concurrently
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Ticket t WHERE t.ticketCode = :ticketCode")
    Optional<Ticket> findByTicketCodeForUpdate(@Param("ticketCode") String ticketCode);

    long countByRegistration_Event_IdAndStatusIgnoreCase(Long eventId, String status);

    long countByStatusIgnoreCase(String status);

    void deleteByRegistration_Id(Long registrationId);

    void deleteByRegistration_Event_Id(Long eventId);
}
