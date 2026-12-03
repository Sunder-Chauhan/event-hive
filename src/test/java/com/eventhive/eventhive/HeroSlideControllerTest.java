package com.eventhive.eventhive;

import com.eventhive.eventhive.entity.User;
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

import java.nio.file.Path;
import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HeroSlideControllerTest {

    @TempDir
    static Path tempSlideDir;

    @DynamicPropertySource
    static void overrideSlideUploadDir(DynamicPropertyRegistry registry) {
        registry.add("app.slides.upload-dir", () -> tempSlideDir.toAbsolutePath().toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void supportsPublicSlidesAndAdminOnlyImageUploadValidationAndReset() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = createTempUser("Slide Admin " + suffix, "slide_admin_" + suffix + "@college.edu", "ADMIN");
        User organizer = createTempUser("Slide Club " + suffix, "slide_club_" + suffix + "@college.edu", "ORGANIZER");

        // Always returns 3 ordered slots publicly
        mockMvc.perform(get("/api/slides"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].slotNumber").value(1))
                .andExpect(jsonPath("$[1].slotNumber").value(2))
                .andExpect(jsonPath("$[2].slotNumber").value(3));

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01};
        MockMultipartFile pngFile = new MockMultipartFile("file", "campus-banner.png", "image/png", pngBytes);

        // Unauthenticated and non-admin callers cannot modify hero slides
        mockMvc.perform(multipart("/api/slides/2").file(pngFile))
                .andExpect(status().isUnauthorized());

        MockHttpSession clubSession = new MockHttpSession();
        clubSession.setAttribute("userId", organizer.getId());
        mockMvc.perform(multipart("/api/slides/2").file(pngFile).session(clubSession))
                .andExpect(status().isForbidden());

        // Reject video file uploaded into photo-only slide slot
        MockHttpSession adminSession = new MockHttpSession();
        adminSession.setAttribute("userId", admin.getId());
        byte[] mp4Header = new byte[]{0x00, 0x00, 0x00, 0x18, 'f', 't', 'y', 'p', 'm', 'p', '4', '2'};
        MockMultipartFile mp4File = new MockMultipartFile("file", "clip.mp4", "video/mp4", mp4Header);

        mockMvc.perform(multipart("/api/slides/2").file(mp4File).session(adminSession))
                .andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/api/slides/4").file(pngFile).session(adminSession))
                .andExpect(status().isBadRequest());

        // Admin updates Slide 2 with valid PNG + custom title/subtitle
        MvcResult uploadResult = mockMvc.perform(multipart("/api/slides/2")
                        .file(pngFile)
                        .param("title", "Annual Tech Fest 2026")
                        .param("subtitle", "Check schedules, sign up, and browse event highlights.")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slotNumber").value(2))
                .andExpect(jsonPath("$.hasCustomImage").value(true))
                .andExpect(jsonPath("$.title").value("Annual Tech Fest 2026"))
                .andExpect(jsonPath("$.imageUrl", startsWith("/api/slides/2/image?v=")))
                .andReturn();

        JSONObject savedSlide = new JSONObject(uploadResult.getResponse().getContentAsString());
        String imageUrl = savedSlide.getString("imageUrl");

        mockMvc.perform(get(imageUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(pngBytes));

        // Reset Slide 2 back to default
        mockMvc.perform(delete("/api/slides/2").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slotNumber").value(2))
                .andExpect(jsonPath("$.hasCustomImage").value(false));

        mockMvc.perform(get("/api/slides/2/image"))
                .andExpect(status().isNotFound());
    }

    private User createTempUser(String name, String email, String role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword("encoded-placeholder");
        u.setRole(role);
        u.setVerified(true);
        return userRepository.save(u);
    }
}
