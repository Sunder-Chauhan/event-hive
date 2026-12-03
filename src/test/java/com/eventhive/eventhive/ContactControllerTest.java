package com.eventhive.eventhive;

import com.eventhive.eventhive.entity.User;
import com.eventhive.eventhive.repository.UserRepository;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ContactControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void supportsPublicContactSubmissionAndAdminReviewLifecycle() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = createTempUser("Contact Admin " + suffix, "contact_admin_" + suffix + "@mycollege.ac.in", "ADMIN");
        User student = createTempUser("Contact Student " + suffix, "contact_student_" + suffix + "@mycollege.ac.in", "STUDENT");

        // Rejects invalid email/blank fields
        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Asha\",\"email\":\"not-an-email\",\"subject\":\"Help\",\"message\":\"Hi\"}"))
                .andExpect(status().isBadRequest());

        // Public contact form submission succeeds
        String validPayload = new JSONObject()
                .put("name", "Rohan Sharma")
                .put("email", "rohan@mycollege.ac.in")
                .put("subject", "Event Certificate Query")
                .put("message", "Could you confirm when Hackathon 2K26 photos will be uploaded?")
                .toString();

        MvcResult submitResult = mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.contactEmail").value("eventhive@mycollege.ac.in"))
                .andExpect(jsonPath("$.message", containsString("eventhive@mycollege.ac.in")))
                .andReturn();

        long inquiryId = new JSONObject(submitResult.getResponse().getContentAsString()).getLong("id");

        // Unauthenticated and student requests cannot view or mutate inquiries
        mockMvc.perform(get("/api/contact")).andExpect(status().isUnauthorized());

        MockHttpSession studentSession = new MockHttpSession();
        studentSession.setAttribute("userId", student.getId());
        mockMvc.perform(get("/api/contact").session(studentSession)).andExpect(status().isForbidden());

        // Admin views, marks resolved, and deletes inquiry
        MockHttpSession adminSession = new MockHttpSession();
        adminSession.setAttribute("userId", admin.getId());

        mockMvc.perform(get("/api/contact").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(0)));

        mockMvc.perform(patch("/api/contact/" + inquiryId + "/status")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(delete("/api/contact/" + inquiryId).session(adminSession))
                .andExpect(status().isOk());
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
