package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.Event;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByApprovalStatusIgnoreCaseOrderByStartDateTimeAsc(String approvalStatus);

    List<Event> findByOrganizer_IdOrderByCreatedAtDesc(Long organizerId);

    List<Event> findAllByOrderByCreatedAtDesc();

    long countByApprovalStatusIgnoreCase(String approvalStatus);

    @Query("SELECT COALESCE(e.category, 'General'), COUNT(e) FROM Event e GROUP BY e.category ORDER BY COUNT(e) DESC")
    List<Object[]> countEventsGroupedByCategory();

    // Lock the event row during registration so two students cannot take the last seat together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") Long id);
}
