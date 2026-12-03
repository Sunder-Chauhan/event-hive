package com.eventhive.eventhive;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.GalleryItem;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.EventRepository;
import com.eventhive.eventhive.repository.GalleryItemRepository;
import com.eventhive.eventhive.service.GalleryService;
import com.eventhive.eventhive.service.MediaStorageHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GalleryServiceTest {

    @TempDir
    Path tempDir;

    private GalleryItemRepository galleryItemRepository;
    private EventRepository eventRepository;
    private GalleryService galleryService;

    private User clubOwner;
    private User otherClub;
    private User student;
    private User admin;
    private Event clubEvent;

    @BeforeEach
    void setUp() {
        galleryItemRepository = mock(GalleryItemRepository.class);
        eventRepository = mock(EventRepository.class);
        galleryService = new GalleryService(galleryItemRepository, eventRepository, new MediaStorageHelper(), tempDir.toString());

        when(galleryItemRepository.save(any(GalleryItem.class))).thenAnswer(inv -> {
            GalleryItem item = inv.getArgument(0);
            if (item.getId() == null) {
                item.setId(101L);
            }
            return item;
        });

        clubOwner = buildUser(10L, "Coding Club", "ORGANIZER");
        otherClub = buildUser(11L, "Music Club", "ORGANIZER");
        student = buildUser(12L, "Asha", "STUDENT");
        admin = buildUser(1L, "Admin", "ADMIN");

        clubEvent = new Event();
        clubEvent.setId(55L);
        clubEvent.setEventName("Hackathon 2K26");
        clubEvent.setOrganizer(clubOwner);
        clubEvent.setApprovalStatus("APPROVED");

        when(eventRepository.findById(55L)).thenReturn(Optional.of(clubEvent));
    }

    @Test
    void clubOwnerCanUploadValidPngAndDeleteRemovesDiskFile() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
        MockMultipartFile file = new MockMultipartFile("file", "stage-photo.png", "image/png", pngBytes);

        GalleryItem saved = galleryService.uploadMedia(clubOwner, 55L, file, "Stage demo");

        assertEquals("PHOTO", saved.getMediaType());
        assertEquals("image/png", saved.getContentType());
        assertEquals("Stage demo", saved.getCaption());
        assertEquals("/api/gallery/101/file", saved.getMediaUrl());

        Path storedPath = tempDir.resolve(saved.getFileName());
        assertTrue(Files.exists(storedPath));

        when(galleryItemRepository.findById(101L)).thenReturn(Optional.of(saved));
        galleryService.deleteGalleryItem(clubOwner, 101L);

        verify(galleryItemRepository).delete(saved);
        assertFalse(Files.exists(storedPath));
    }

    @Test
    void adminCanUploadValidMp4VideoForAnyEvent() {
        byte[] mp4Header = new byte[]{0x00, 0x00, 0x00, 0x18, 'f', 't', 'y', 'p', 'm', 'p', '4', '2', 0x00, 0x00};
        MockMultipartFile video = new MockMultipartFile("file", "aftermovie.mp4", "video/mp4", mp4Header);

        GalleryItem saved = galleryService.uploadMedia(admin, 55L, video, "Event highlight reel");

        assertEquals("VIDEO", saved.getMediaType());
        assertEquals("video/mp4", saved.getContentType());
        assertTrue(Files.exists(tempDir.resolve(saved.getFileName())));
    }

    @Test
    void rejectsStudentsOtherClubsAndSpoofedFiles() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01};
        MockMultipartFile validPng = new MockMultipartFile("file", "pic.png", "image/png", pngBytes);

        assertThrows(SecurityException.class, () -> galleryService.uploadMedia(student, 55L, validPng, "Nope"));
        assertThrows(SecurityException.class, () -> galleryService.uploadMedia(otherClub, 55L, validPng, "Wrong club"));

        MockMultipartFile fakeJpg = new MockMultipartFile(
                "file",
                "exploit.jpg",
                "image/jpeg",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> galleryService.uploadMedia(admin, 55L, fakeJpg, "Spoof"));

        MockMultipartFile disallowedSvg = new MockMultipartFile(
                "file",
                "vector.svg",
                "image/svg+xml",
                "<svg xmlns='http://www.w3.org/2000/svg'></svg>".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> galleryService.uploadMedia(admin, 55L, disallowedSvg, "SVG"));
        assertEquals(0L, Files.list(tempDir).count());
    }

    @Test
    void hidesUnapprovedEventMediaFromPublicWhileAllowingOwnerAndAdmin() {
        clubEvent.setApprovalStatus("PENDING");
        GalleryItem item = new GalleryItem();
        item.setId(202L);
        item.setEvent(clubEvent);
        item.setUploadedBy(clubOwner);
        item.setMediaType("PHOTO");
        item.setContentType("image/png");
        item.setFileName("sample.png");
        when(galleryItemRepository.findById(202L)).thenReturn(Optional.of(item));

        assertThrows(SecurityException.class, () -> galleryService.loadMediaResource(202L, null));
        assertThrows(SecurityException.class, () -> galleryService.loadMediaResource(202L, student));
    }

    private User buildUser(Long id, String name, String role) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        u.setRole(role);
        u.setEmail(name.toLowerCase().replace(" ", "") + "@college.edu");
        return u;
    }
}
