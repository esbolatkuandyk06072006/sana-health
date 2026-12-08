package com.sana.health;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationIinIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AiChatMessageRepository aiChatMessageRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PrescriptionRepository prescriptionRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private LabResultRepository labResultRepository;
    @Autowired private AllergyRepository allergyRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private DoctorProfileRepository doctorProfileRepository;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        aiChatMessageRepository.deleteAll();
        notificationRepository.deleteAll();
        prescriptionRepository.deleteAll();
        appointmentRepository.deleteAll();
        labResultRepository.deleteAll();
        allergyRepository.deleteAll();
        medicalRecordRepository.deleteAll();
        doctorProfileRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Validates 12-digit RK IIN, parses birthDate/gender, auto-creates EMR with blood type & allergies, and rejects duplicate IIN")
    void shouldRegisterWithIinAndAutoCreateEmr() throws Exception {
        // 1. Reject short / malformed IIN (@Pattern validation -> 400)
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "iin", "12345",
                    "email", "bad@sana.app",
                    "password", "Pass1234!",
                    "fullName", "Тест Пациент"
                ))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // 2. Reject invalid calendar date / century digit in 12-digit IIN
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "iin", "991335912345",
                    "email", "bad2@sana.app",
                    "password", "Pass1234!",
                    "fullName", "Тест Пациент"
                ))))
            .andExpect(status().isBadRequest());

        // 3. Valid RK IIN (030514551234 -> 2003-05-14, MALE) + medical profile -> 201 Created + JWT + auto EMR
        Map<String, Object> validPayload = Map.of(
            "iin", "030514551234",
            "email", "nurlan.iin@sana.app",
            "password", "Patient123!",
            "fullName", "Нурлан Сериков",
            "phone", "+7 (707) 555-44-33",
            "bloodType", "A+",
            "allergies", List.of("Пенициллин", "Пыльца"),
            "chronicConditions", "Сезонный ринит",
            "emergencyContact", "Мама +7 (701) 111-22-33"
        );

        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validPayload)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.requiresTwoFactor").value(false))
            .andExpect(jsonPath("$.user.iin").value("030514551234"))
            .andExpect(jsonPath("$.user.birthDate").value("2003-05-14"))
            .andExpect(jsonPath("$.user.gender").value("MALE"))
            .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String token = regJson.get("accessToken").asText();

        // 4. Verify auto-created EMR via GET /api/v1/emr/me
        MvcResult emrRes = mockMvc.perform(get("/api/v1/emr/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.bloodType").value("A+"))
            .andExpect(jsonPath("$.chronicConditions").value("Сезонный ринит"))
            .andExpect(jsonPath("$.emergencyContact").value("Мама +7 (701) 111-22-33"))
            .andExpect(jsonPath("$.allergies.length()").value(2))
            .andReturn();

        String emrBody = emrRes.getResponse().getContentAsString();
        assertThat(emrBody).contains("Пенициллин").contains("Penicillin / Amoxicillin").contains("Пыльца");

        // 5. Reject duplicate IIN with different email
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "iin", "030514551234",
                    "email", "another@sana.app",
                    "password", "Patient123!",
                    "fullName", "Другой Пациент"
                ))))
            .andExpect(status().isBadRequest());
    }
}
