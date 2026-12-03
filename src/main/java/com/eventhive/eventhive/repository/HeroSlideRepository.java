package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.HeroSlide;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HeroSlideRepository extends JpaRepository<HeroSlide, Long> {

    Optional<HeroSlide> findBySlotNumber(Integer slotNumber);

    List<HeroSlide> findAllByOrderBySlotNumberAsc();
}
