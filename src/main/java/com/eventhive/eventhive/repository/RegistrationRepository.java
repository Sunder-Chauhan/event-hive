package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    Optional<Registration> findByStudent_IdAndEvent_Id(Long studentId, Long eventId);

    List<Registration> findByStudent_IdOrderByRegistrationDateDesc(Long studentId);

    List<Registration> findByEvent_IdOrderByRegistrationDateDesc(Long eventId);

    long countByEvent_IdAndStatusIgnoreCase(Long eventId, String status);

    long countByStatusIgnoreCase(String status);

    void deleteByEvent_Id(Long eventId);
}
