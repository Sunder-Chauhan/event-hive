package com.eventhive.eventhive;

import com.eventhive.eventhive.entity.Event;
import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.EventRepository;
import com.eventhive.eventhive.repository.UserRepository;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GalleryControllerTest {

    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void overrideUploadDir(DynamicPropertyRegistry registry) {
        registry.add("app.gallery.upload-dir", () -> tempUploadDir.toAbsolutePath().toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Test
    void supportsAuthorizedMultipartUploadByteRangeVideoStreamingAndDelete() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = createTempUser("Test Admin " + suffix, "gallery_admin_" + suffix + "@college.edu", "ADMIN", null);
        User student = createTempUser("Test Student " + suffix, "gallery_student_" + suffix + "@college.edu", "STUDENT", null);
        Event event = createTempEvent(admin, "Gallery Smoke Event " + suffix, "APPROVED");

        // Unauthenticated requests are blocked
        mockMvc.perform(get("/api/gallery/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/gallery/admin")).andExpect(status().isUnauthorized());

        // Student cannot upload gallery media
        MockHttpSession studentSession = new MockHttpSession();
        studentSession.setAttribute("userId", student.getId());
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01};
        MockMultipartFile pngFile = new MockMultipartFile("file", "photo.png", "image/png", pngBytes);

        mockMvc.perform(multipart("/api/gallery/upload")
                        .file(pngFile)
                        .param("eventId", String.valueOf(event.getId()))
                        .session(studentSession))
                .andExpect(status().isForbidden());

        // Admin uploads MP4 highlight video
        MockHttpSession adminSession = new MockHttpSession();
        adminSession.setAttribute("userId", admin.getId());
        byte[] mp4Bytes = new byte[]{
                0x00, 0x00, 0x00, 0x18, 'f', 't', 'y', 'p', 'm', 'p', '4', '2',
                0x00, 0x00, 0x00, 0x00, 'm', 'p', '4', '2', 'i', 's', 'o', 'm'
        };
        MockMultipartFile mp4File = new MockMultipartFile("file", "highlight.mp4", "video/mp4", mp4Bytes);

        MvcResult uploadResult = mockMvc.perform(multipart("/api/gallery/upload")
                        .file(mp4File)
                        .param("eventId", String.valueOf(event.getId()))
                        .param("caption", "Aftermovie test clip")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mediaType").value("VIDEO"))
                .andExpect(jsonPath("$.caption").value("Aftermovie test clip"))
                .andReturn();

        JSONObject uploadedJson = new JSONObject(uploadResult.getResponse().getContentAsString());
        long galleryId = uploadedJson.getLong("id");
        String mediaUrl = uploadedJson.getString("mediaUrl");

        // Public gallery lists the approved event's uploaded video
        mockMvc.perform(get("/api/gallery").param("eventId", String.valueOf(event.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(0)))
                .andExpect(jsonPath("$[0].id").value(galleryId));

        // Media endpoint advertises Accept-Ranges and supports 206 Partial Content for HTML5 video seeking
        mockMvc.perform(get(mediaUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("Accept-Ranges", "bytes"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.valueOf("video/mp4")));

        mockMvc.perform(get(mediaUrl).header("Range", "bytes=0-7"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", containsString("bytes 0-7/" + mp4Bytes.length)))
                .andExpect(result -> assertEquals(8, result.getResponse().getContentAsByteArray().length));

        // Admin deletes the uploaded video
        mockMvc.perform(delete("/api/gallery/" + galleryId).session(adminSession))
                .andExpect(status().isOk());

        mockMvc.perform(get(mediaUrl))
                .andExpect(status().isNotFound());
    }

    private User createTempUser(String name, String email, String role, String clubId) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword("encoded-placeholder");
        u.setRole(role);
        u.setClubId(clubId);
        u.setVerified(true);
        return userRepository.save(u);
    }

    private Event createTempEvent(User organizer, String title, String approvalStatus) {
        Event e = new Event();
        e.setEventName(title);
        e.setDescription("Temporary integration test event");
        e.setCategory("Technology");
        e.setVenue("Seminar Hall");
        e.setStartDateTime(LocalDateTime.now().plusDays(2));
        e.setEndDateTime(LocalDateTime.now().plusDays(2).plusHours(3));
        e.setRegistrationDeadline(LocalDateTime.now().plusDays(1));
        e.setCapacity(50);
        e.setPaid(false);
        e.setFee(BigDecimal.ZERO);
        e.setApprovalStatus(approvalStatus);
        e.setOrganizer(organizer);
        e.setOrganizerName(organizer.getFullName());
        return eventRepository.save(e);
    }
}
