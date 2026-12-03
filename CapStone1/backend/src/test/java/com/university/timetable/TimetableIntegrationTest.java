package com.university.timetable;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TimetableIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthAndRbacAuthFlowWork() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // Login as Admin (seeded by DataInitializer)
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        JsonNode adminJson = objectMapper.readTree(adminLogin.getResponse().getContentAsString());
        String adminToken = adminJson.get("token").asText();

        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(12))
                .andExpect(jsonPath("$.totalFaculty").value(5))
                .andExpect(jsonPath("$.totalCourses").value(7));

        // Login as Student and verify RBAC forbids /api/admin/**
        MvcResult stuLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"stu.aarav\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();

        String stuToken = objectMapper.readTree(stuLogin.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/student/me")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student.rollNumber").value("2024CSE001"));
    }
}
