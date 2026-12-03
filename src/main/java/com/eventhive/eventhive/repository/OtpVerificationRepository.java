package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    Optional<OtpVerification> findTopByUser_IdAndVerifiedAtIsNullOrderByIdDesc(Long userId);
}
