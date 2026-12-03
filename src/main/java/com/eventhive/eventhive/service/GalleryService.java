package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.GalleryItem;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.EventRepository;
import com.eventhive.eventhive.repository.GalleryItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class GalleryService {

    public static final long MAX_FILE_SIZE_BYTES = MediaStorageHelper.MAX_FILE_SIZE_BYTES;
    private static final int MAX_CAPTION_LENGTH = 500;

    private final GalleryItemRepository galleryItemRepository;
    private final EventRepository eventRepository;
    private final MediaStorageHelper mediaStorageHelper;
    private final Path uploadRoot;

    public GalleryService(GalleryItemRepository galleryItemRepository,
                          EventRepository eventRepository,
                          MediaStorageHelper mediaStorageHelper,
                          @Value("${app.gallery.upload-dir:uploads/gallery}") String uploadDir) {
        this.galleryItemRepository = galleryItemRepository;
        this.eventRepository = eventRepository;
        this.mediaStorageHelper = mediaStorageHelper;
        this.uploadRoot = mediaStorageHelper.initDirectory(uploadDir);
    }

    /** Return approved-event gallery items filtered optionally by event, type, and search text. */
    public List<GalleryItem> getPublicGallery(Long eventId, String mediaType, String search) {
        List<GalleryItem> baseItems = eventId != null
                ? galleryItemRepository.findByEvent_IdAndEvent_ApprovalStatusIgnoreCaseOrderByCreatedAtDescIdDesc(eventId, "APPROVED")
                : galleryItemRepository.findByEvent_ApprovalStatusIgnoreCaseOrderByCreatedAtDescIdDesc("APPROVED");

        return filterItems(baseItems, mediaType, search);
    }

    /** Return gallery items belonging to the logged-in club organizer. */
    public List<GalleryItem> getOrganizerGallery(User organizer) {
        return galleryItemRepository.findByEvent_Organizer_IdOrUploadedBy_IdOrderByCreatedAtDescIdDesc(
                organizer.getId(),
                organizer.getId()
        );
    }

    /** Return all gallery items across all events for admin review and moderation. */
    public List<GalleryItem> getAllGalleryForAdmin() {
        return galleryItemRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    /** Validate, store, and persist an uploaded photo or video for a target event. */
    public GalleryItem uploadMedia(User currentUser, Long eventId, MultipartFile file, String caption) {
        if (currentUser == null || !isManager(currentUser)) {
            throw new SecurityException("Only club organizers or admins can upload gallery media.");
        }
        if (eventId == null) {
            throw new IllegalArgumentException("Please select an event for this upload.");
        }

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Selected event was not found."));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUser.getRole());
        boolean isOwner = event.getOrganizerId() != null && event.getOrganizerId().equals(currentUser.getId());
        if (!isAdmin && !isOwner) {
            throw new SecurityException("Clubs can only upload gallery media to their own events.");
        }

        MediaStorageHelper.StoredFileResult stored = mediaStorageHelper.storeValidatedFile(
                file,
                uploadRoot,
                MediaStorageHelper.GALLERY_EXTENSIONS,
                "Unsupported file type. Upload JPG, PNG, GIF, WEBP photos or MP4, WEBM, OGG, MOV videos."
        );

        String cleanCaption = caption != null ? caption.trim() : "";
        if (cleanCaption.length() > MAX_CAPTION_LENGTH) {
            cleanCaption = cleanCaption.substring(0, MAX_CAPTION_LENGTH);
        }

        GalleryItem item = new GalleryItem();
        item.setEvent(event);
        item.setUploadedBy(currentUser);
        item.setUploaderName(currentUser.getFullName());
        item.setMediaType(stored.mediaType());
        item.setCaption(cleanCaption.isEmpty() ? null : cleanCaption);
        item.setFileName(stored.storedFileName());
        item.setOriginalFileName(stored.originalFileName());
        item.setContentType(stored.contentType());
        item.setFileSize(stored.fileSize());

        try {
            return galleryItemRepository.save(item);
        } catch (RuntimeException e) {
            mediaStorageHelper.deleteQuietly(uploadRoot, stored.storedFileName());
            throw e;
        }
    }

    /** Resolve an authorized media resource for inline rendering or ranged video playback. */
    public MediaResourcePayload loadMediaResource(Long id, User currentUser) {
        GalleryItem item = galleryItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gallery item not found."));

        Event event = item.getEvent();
        boolean eventApproved = event != null && "APPROVED".equalsIgnoreCase(event.getApprovalStatus());
        if (!eventApproved) {
            boolean isAdmin = currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.getRole());
            boolean isEventOwner = currentUser != null && event != null && currentUser.getId().equals(event.getOrganizerId());
            boolean isUploader = currentUser != null && currentUser.getId().equals(item.getUploadedById());
            if (!isAdmin && !isEventOwner && !isUploader) {
                throw new SecurityException("This media is not publicly visible until its event is approved.");
            }
        }

        Resource resource = mediaStorageHelper.loadSafeResource(uploadRoot, item.getFileName());
        MediaType mediaType = mediaStorageHelper.parseContentType(item.getContentType());
        return new MediaResourcePayload(item, resource, mediaType);
    }

    /** Delete one gallery item after verifying admin or owning-club permissions. */
    @Transactional
    public void deleteGalleryItem(User currentUser, Long id) {
        if (currentUser == null || !isManager(currentUser)) {
            throw new SecurityException("Only club organizers or admins can delete gallery media.");
        }

        GalleryItem item = galleryItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gallery item not found."));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUser.getRole());
        boolean isEventOwner = item.getEvent() != null && currentUser.getId().equals(item.getEvent().getOrganizerId());
        boolean isUploader = currentUser.getId().equals(item.getUploadedById());
        if (!isAdmin && !isEventOwner && !isUploader) {
            throw new SecurityException("You can only delete your own club gallery uploads.");
        }

        String fileName = item.getFileName();
        galleryItemRepository.delete(item);
        mediaStorageHelper.deleteQuietly(uploadRoot, fileName);
    }

    /** Remove all gallery records and disk files associated with an event being deleted. */
    @Transactional
    public void deleteGalleryItemsForEvent(Long eventId) {
        List<GalleryItem> items = galleryItemRepository.findByEvent_Id(eventId);
        if (items.isEmpty()) {
            return;
        }
        List<String> filesToRemove = new ArrayList<>();
        for (GalleryItem item : items) {
            filesToRemove.add(item.getFileName());
        }
        galleryItemRepository.deleteAll(items);
        for (String fileName : filesToRemove) {
            mediaStorageHelper.deleteQuietly(uploadRoot, fileName);
        }
    }

    private List<GalleryItem> filterItems(List<GalleryItem> items, String mediaType, String search) {
        String normalizedType = mediaType != null ? mediaType.trim().toUpperCase(Locale.ROOT) : "";
        String normalizedQuery = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";

        if (normalizedType.isEmpty() && normalizedQuery.isEmpty()) {
            return items;
        }

        List<GalleryItem> filtered = new ArrayList<>();
        for (GalleryItem item : items) {
            if (!normalizedType.isEmpty() && !"ALL".equals(normalizedType)
                    && !normalizedType.equalsIgnoreCase(item.getMediaType())) {
                continue;
            }
            if (!normalizedQuery.isEmpty() && !matchesSearch(item, normalizedQuery)) {
                continue;
            }
            filtered.add(item);
        }
        return filtered;
    }

    private boolean matchesSearch(GalleryItem item, String query) {
        return containsIgnoreCase(item.getCaption(), query)
                || containsIgnoreCase(item.getEventName(), query)
                || containsIgnoreCase(item.getEventCategory(), query)
                || containsIgnoreCase(item.getUploadedByName(), query)
                || containsIgnoreCase(item.getOriginalFileName(), query);
    }

    private boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    private boolean isManager(User user) {
        String role = user.getRole();
        return "ORGANIZER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    public record MediaResourcePayload(GalleryItem item, Resource resource, MediaType mediaType) {
    }
}
