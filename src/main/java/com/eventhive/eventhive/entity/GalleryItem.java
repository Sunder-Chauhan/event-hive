package com.eventhive.eventhive.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gallery_items")
public class GalleryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "event_id", nullable = false)
    @JsonIgnore
    private Event event;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "uploaded_by_id")
    @JsonIgnore
    private User uploadedBy;

    private String uploaderName;

    @Column(nullable = false, length = 20)
    private String mediaType;

    @Column(length = 500)
    private String caption;

    @Column(nullable = false)
    @JsonIgnore
    private String fileName;

    private String originalFileName;

    @Column(nullable = false, length = 100)
    private String contentType;

    private Long fileSize;

    private LocalDateTime createdAt;

    public GalleryItem() {
    }

    @PrePersist
    public void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public String getUploaderName() {
        return uploaderName;
    }

    public void setUploaderName(String uploaderName) {
        this.uploaderName = uploaderName;
    }

    public String getMediaType() {
        return mediaType;
    }

    public void setMediaType(String mediaType) {
        this.mediaType = mediaType;
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Transient
    public Long getEventId() {
        return event != null ? event.getId() : null;
    }

    @Transient
    public String getEventName() {
        return event != null ? event.getEventName() : null;
    }

    @Transient
    public String getEventCategory() {
        return event != null ? event.getCategory() : null;
    }

    @Transient
    public String getEventApprovalStatus() {
        return event != null ? event.getApprovalStatus() : null;
    }

    @Transient
    public Long getUploadedById() {
        return uploadedBy != null ? uploadedBy.getId() : null;
    }

    @Transient
    public String getUploadedByName() {
        if (uploaderName != null && !uploaderName.trim().isEmpty()) {
            return uploaderName;
        }
        return uploadedBy != null ? uploadedBy.getFullName() : "Campus Organizer";
    }

    @Transient
    public String getUploadedByRole() {
        return uploadedBy != null ? uploadedBy.getRole() : null;
    }

    @Transient
    public String getMediaUrl() {
        return id != null ? "/api/gallery/" + id + "/file" : null;
    }
}
