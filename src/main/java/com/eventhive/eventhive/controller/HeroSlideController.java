package com.eventhive.eventhive.controller;

import com.eventhive.eventhive.entity.HeroSlide;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.service.HeroSlideService;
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
@RequestMapping("/api/slides")
public class HeroSlideController {

    private final HeroSlideService heroSlideService;
    private final UserService userService;

    public HeroSlideController(HeroSlideService heroSlideService, UserService userService) {
        this.heroSlideService = heroSlideService;
        this.userService = userService;
    }

    /** Public endpoint returning the 3 homepage slideshow slots (custom or default). */
    @GetMapping
    public List<HeroSlide> getSlides() {
        return heroSlideService.getAllSlidesOrdered();
    }

    /** Serve the uploaded custom image for slide slot 1, 2, or 3. */
    @GetMapping("/{slotNumber}/image")
    public ResponseEntity<?> getSlideImage(@PathVariable int slotNumber) {
        try {
            HeroSlideService.SlideImagePayload payload = heroSlideService.loadSlideImage(slotNumber);
            Resource resource = payload.resource();
            String safeName = payload.slide().getOriginalFileName() != null
                    ? payload.slide().getOriginalFileName()
                    : "slide-" + slotNumber;
            ContentDisposition disposition = ContentDisposition.inline()
                    .filename(safeName, StandardCharsets.UTF_8)
                    .build();

            return ResponseEntity.ok()
                    .contentType(payload.mediaType())
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                    .header("X-Content-Type-Options", "nosniff")
                    .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                    .body(resource);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        }
    }

    /** Admin upload/update for one of the 3 homepage hero slideshow slots. */
    @PostMapping(value = "/{slotNumber}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upsertSlide(@PathVariable int slotNumber,
                                         @RequestParam(value = "file", required = false) MultipartFile file,
                                         @RequestParam(value = "title", required = false) String title,
                                         @RequestParam(value = "subtitle", required = false) String subtitle,
                                         HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return ResponseEntity.status(403).body(Map.of("message", "Only admins can update homepage slideshow images."));
        }

        try {
            HeroSlide saved = heroSlideService.saveSlide(currentUser, slotNumber, file, title, subtitle);
            return ResponseEntity.ok(saved);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /** Admin reset of a slide slot back to its default banner. */
    @DeleteMapping("/{slotNumber}")
    public ResponseEntity<?> resetSlide(@PathVariable int slotNumber, HttpSession session) {
        User currentUser = getSessionUser(session);
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please log in first."));
        }
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return ResponseEntity.status(403).body(Map.of("message", "Only admins can reset homepage slideshow slides."));
        }

        try {
            return ResponseEntity.ok(heroSlideService.resetSlide(currentUser, slotNumber));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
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
}
