package com.eventhive.eventhive.repository;

import com.eventhive.eventhive.entity.GalleryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GalleryItemRepository extends JpaRepository<GalleryItem, Long> {

    List<GalleryItem> findByEvent_ApprovalStatusIgnoreCaseOrderByCreatedAtDescIdDesc(String approvalStatus);

    List<GalleryItem> findByEvent_IdAndEvent_ApprovalStatusIgnoreCaseOrderByCreatedAtDescIdDesc(Long eventId, String approvalStatus);

    List<GalleryItem> findByEvent_Organizer_IdOrUploadedBy_IdOrderByCreatedAtDescIdDesc(Long organizerId, Long uploadedById);

    List<GalleryItem> findAllByOrderByCreatedAtDescIdDesc();

    List<GalleryItem> findByEvent_Id(Long eventId);
}
