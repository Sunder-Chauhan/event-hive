package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.GalleryItem;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.GalleryService;
import com.eventhive.eventhive.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/gallery")
public class GalleryController {

    private final GalleryService galleryService;
    private final UserService userService;

    public GalleryController(GalleryService galleryService, UserService userService) {
        this.galleryService = galleryService;
        this.userService = userService;
    }

    /** Public gallery feed containing photos and videos from approved events. */
    @GetMapping
    public List<GalleryItem> getPublicGallery(@RequestParam(required = false) Long eventId,
                                              @RequestParam(required = false) String mediaType,
                                              @RequestParam(required = false) String search) {
        return galleryService.getPublicGallery(eventId, mediaType, search);
    }

    /** Logged-in club organizer's gallery uploads and event media. */
    @GetMapping("/my")
    public ResponseEntity<?> getMyGallery(HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        if (!isManager(currentUser)) {
            return ResponseEntity.status(403).body(Map.of("message", "Only club organizers or admins can manage gallery uploads."));
        }

        return ResponseEntity.ok(galleryService.getOrganizerGallery(currentUser));
    }

    /** Admin-wide list of all uploaded photos and videos across all clubs and events. */
    @GetMapping("/admin")
    public ResponseEntity<?> getAllGalleryForAdmin(HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return ResponseEntity.status(403).body(Map.of("message", "Access denied. Admin role required."));
        }

        return ResponseEntity.ok(galleryService.getAllGalleryForAdmin());
    }

    /** Upload a photo or video linked to an event (club owners for own events, admin for any event). */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadGalleryMedia(@RequestParam("eventId") Long eventId,
                                                @RequestParam("file") MultipartFile file,
                                                @RequestParam(value = "caption", required = false) String caption,
                                                HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        if (!isManager(currentUser)) {
            return ResponseEntity.status(403).body(Map.of("message", "Only club organizers or admins can upload gallery media."));
        }

        try {
            GalleryItem saved = galleryService.uploadMedia(currentUser, eventId, file, caption);
            return ResponseEntity.ok(saved);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /** Stream or render a stored photo or video (Spring MVC adds byte-range 206 support for Resource). */
    @GetMapping("/{id}/file")
    public ResponseEntity<?> getGalleryMediaFile(@PathVariable Long id, HttpSession session) {
        User currentUser = getSessionUser(session);
        try {
            GalleryService.MediaResourcePayload payload = galleryService.loadMediaResource(id, currentUser);
            Resource resource = payload.resource();
            String safeName = payload.item().getOriginalFileName() != null
                    ? payload.item().getOriginalFileName()
                    : "media";
            ContentDisposition disposition = ContentDisposition.inline()
                    .filename(safeName, StandardCharsets.UTF_8)
                    .build();

            return ResponseEntity.ok()
                    .contentType(payload.mediaType())
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                    .header("X-Content-Type-Options", "nosniff")
                    .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                    .body(resource);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        }
    }

    /** Delete a gallery item (admin or owning club organizer). */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteGalleryItem(@PathVariable Long id, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        if (!isManager(currentUser)) {
            return ResponseEntity.status(403).body(Map.of("message", "Only club organizers or admins can delete gallery media."));
        }

        try {
            galleryService.deleteGalleryItem(currentUser, id);
            return ResponseEntity.ok(Map.of("message", "Gallery media deleted successfully."));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        }
    }

    private User getSessionUser(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return null;
        }
        Optional<User> userOpt = userService.findById((Long) userIdObj);
        if (userOpt.isEmpty()) {
            session.invalidate();
            return null;
        }
        return userOpt.get();
    }

    private boolean isManager(User user) {
        String role = user.getRole();
        return "ORGANIZER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }
}
