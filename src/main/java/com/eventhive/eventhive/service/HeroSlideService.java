package com.eventhive.eventhive.service;

import com.eventhive.eventhive.entity.HeroSlide;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.HeroSlideRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HeroSlideService {

    public static final int MIN_SLOT = 1;
    public static final int MAX_SLOT = 3;
    private static final int MAX_TITLE_LENGTH = 150;
    private static final int MAX_SUBTITLE_LENGTH = 400;

    private static final Map<Integer, SlideDefaults> DEFAULTS = Map.of(
            1, new SlideDefaults(
                    "Find Events Happening on Campus",
                    "Browse events, sign up in seconds, check live schedules, and explore campus gallery highlights."
            ),
            2, new SlideDefaults(
                    "Check Event Schedules & Live Seats",
                    "Track timings, venues, upcoming workshops, and seat availability from a single dashboard."
            ),
            3, new SlideDefaults(
                    "Explore Campus Photos & Video Moments",
                    "Relive technical fests, cultural programs, and club celebrations in the EventHive Gallery."
            )
    );

    private final HeroSlideRepository heroSlideRepository;
    private final MediaStorageHelper mediaStorageHelper;
    private final Path uploadRoot;

    public HeroSlideService(HeroSlideRepository heroSlideRepository,
                            MediaStorageHelper mediaStorageHelper,
                            @Value("${app.slides.upload-dir:uploads/slides}") String uploadDir) {
        this.heroSlideRepository = heroSlideRepository;
        this.mediaStorageHelper = mediaStorageHelper;
        this.uploadRoot = mediaStorageHelper.initDirectory(uploadDir);
    }

    /** Always return all 3 homepage slides in order (1, 2, 3), filling defaults for uncustomized slots. */
    public List<HeroSlide> getAllSlidesOrdered() {
        Map<Integer, HeroSlide> bySlot = new HashMap<>();
        for (HeroSlide slide : heroSlideRepository.findAllByOrderBySlotNumberAsc()) {
            bySlot.put(slide.getSlotNumber(), slide);
        }

        List<HeroSlide> result = new ArrayList<>(MAX_SLOT);
        for (int slot = MIN_SLOT; slot <= MAX_SLOT; slot++) {
            HeroSlide existing = bySlot.get(slot);
            if (existing != null) {
                SlideDefaults defaults = DEFAULTS.get(slot);
                if (isBlank(existing.getTitle())) {
                    existing.setTitle(defaults.title());
                }
                if (isBlank(existing.getSubtitle())) {
                    existing.setSubtitle(defaults.subtitle());
                }
                result.add(existing);
            } else {
                result.add(buildDefaultSlide(slot));
            }
        }
        return result;
    }

    /** Create or update one of the 3 homepage slide slots with a new photo and/or custom copy. */
    @Transactional
    public HeroSlide saveSlide(User adminUser,
                               int slotNumber,
                               MultipartFile file,
                               String title,
                               String subtitle) {
        if (adminUser == null || !"ADMIN".equalsIgnoreCase(adminUser.getRole())) {
            throw new SecurityException("Only admins can update homepage slideshow images.");
        }
        validateSlot(slotNumber);

        HeroSlide slide = heroSlideRepository.findBySlotNumber(slotNumber)
                .orElseGet(() -> buildDefaultSlide(slotNumber));

        boolean hasFile = file != null && !file.isEmpty();
        if (!hasFile && !slide.isHasCustomImage() && isBlank(title) && isBlank(subtitle)) {
            throw new IllegalArgumentException("Please choose a slideshow image (JPG, PNG, GIF, or WEBP) to upload.");
        }

        String oldFileName = slide.getFileName();
        String newFileName = null;
        if (hasFile) {
            MediaStorageHelper.StoredFileResult stored = mediaStorageHelper.storeValidatedFile(
                    file,
                    uploadRoot,
                    MediaStorageHelper.PHOTO_EXTENSIONS,
                    "Unsupported slideshow image format. Upload a JPG, PNG, GIF, or WEBP image."
            );
            newFileName = stored.storedFileName();
            slide.setFileName(newFileName);
            slide.setOriginalFileName(stored.originalFileName());
            slide.setContentType(stored.contentType());
        }

        SlideDefaults defaults = DEFAULTS.get(slotNumber);
        if (title != null) {
            String trimmedTitle = trimToMax(title, MAX_TITLE_LENGTH);
            slide.setTitle(trimmedTitle.isEmpty() ? defaults.title() : trimmedTitle);
        } else if (isBlank(slide.getTitle())) {
            slide.setTitle(defaults.title());
        }

        if (subtitle != null) {
            String trimmedSubtitle = trimToMax(subtitle, MAX_SUBTITLE_LENGTH);
            slide.setSubtitle(trimmedSubtitle.isEmpty() ? defaults.subtitle() : trimmedSubtitle);
        } else if (isBlank(slide.getSubtitle())) {
            slide.setSubtitle(defaults.subtitle());
        }

        try {
            HeroSlide saved = heroSlideRepository.save(slide);
            if (newFileName != null && oldFileName != null && !oldFileName.equals(newFileName)) {
                mediaStorageHelper.deleteQuietly(uploadRoot, oldFileName);
            }
            return saved;
        } catch (RuntimeException e) {
            if (newFileName != null) {
                mediaStorageHelper.deleteQuietly(uploadRoot, newFileName);
            }
            throw e;
        }
    }

    /** Load the stored custom image resource for a slideshow slot (1..3). */
    public SlideImagePayload loadSlideImage(int slotNumber) {
        validateSlot(slotNumber);
        HeroSlide slide = heroSlideRepository.findBySlotNumber(slotNumber)
                .orElseThrow(() -> new IllegalArgumentException("No custom image configured for slide " + slotNumber + "."));

        if (!slide.isHasCustomImage()) {
            throw new IllegalArgumentException("No custom image configured for slide " + slotNumber + ".");
        }

        Resource resource = mediaStorageHelper.loadSafeResource(uploadRoot, slide.getFileName());
        MediaType mediaType = mediaStorageHelper.parseContentType(slide.getContentType());
        return new SlideImagePayload(slide, resource, mediaType);
    }

    /** Reset a slide slot back to its built-in default banner and text. */
    @Transactional
    public HeroSlide resetSlide(User adminUser, int slotNumber) {
        if (adminUser == null || !"ADMIN".equalsIgnoreCase(adminUser.getRole())) {
            throw new SecurityException("Only admins can reset homepage slideshow slides.");
        }
        validateSlot(slotNumber);

        heroSlideRepository.findBySlotNumber(slotNumber).ifPresent(existing -> {
            String oldFile = existing.getFileName();
            heroSlideRepository.delete(existing);
            mediaStorageHelper.deleteQuietly(uploadRoot, oldFile);
        });
        return buildDefaultSlide(slotNumber);
    }

    private void validateSlot(int slotNumber) {
        if (slotNumber < MIN_SLOT || slotNumber > MAX_SLOT) {
            throw new IllegalArgumentException("Slideshow slot must be 1, 2, or 3.");
        }
    }

    private HeroSlide buildDefaultSlide(int slot) {
        SlideDefaults defaults = DEFAULTS.get(slot);
        HeroSlide slide = new HeroSlide();
        slide.setSlotNumber(slot);
        slide.setTitle(defaults.title());
        slide.setSubtitle(defaults.subtitle());
        return slide;
    }

    private String trimToMax(String raw, int maxLen) {
        String trimmed = raw.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private record SlideDefaults(String title, String subtitle) {
    }

    public record SlideImagePayload(HeroSlide slide, Resource resource, MediaType mediaType) {
    }
}
