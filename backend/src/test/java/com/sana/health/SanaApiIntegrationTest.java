package com.sana.health;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.entity.*;
import com.sana.health.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SanaApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DoctorProfileRepository doctorProfileRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private AllergyRepository allergyRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private PrescriptionRepository prescriptionRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User patient;
    private DoctorProfile doctor;

    @BeforeEach
    void setUp() {
        prescriptionRepository.deleteAll();
        appointmentRepository.deleteAll();
        allergyRepository.deleteAll();
        medicalRecordRepository.deleteAll();
        doctorProfileRepository.deleteAll();
        userRepository.deleteAll();

        patient = userRepository.save(new User(
            "patient@test.sana", passwordEncoder.encode("Patient123!"), "Данияр Тест", "+7707", Role.PATIENT, null
        ));
        MedicalRecord mr = new MedicalRecord();
        mr.setPatient(patient);
        mr.setBloodType("A(II) Rh+");
        mr = medicalRecordRepository.save(mr);
        allergyRepository.save(new Allergy(mr, "Пенициллин", "Penicillin", "HIGH", "Отёк Квинке", LocalDate.now()));

        User docUser = userRepository.save(new User(
            "doctor@test.sana", passwordEncoder.encode("Doctor123!"), "Др. Айгерим", "+7701", Role.DOCTOR, null
        ));
        DoctorProfile dp = new DoctorProfile();
        dp.setUser(docUser);
        dp.setSpecialty("Therapist");
        dp.setSpecialtyRu("Терапевт");
        dp.setSpecialtyKk("Терапевт");
        dp.setDepartment("Терапия");
        dp.setRoomNumber("204");
        dp.setExperienceYears(10);
        dp.setRating(4.9);
        dp.setReviewCount(50);
        dp.setConsultationFee(12000);
        doctor = doctorProfileRepository.save(dp);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    @Test
    @DisplayName("End-to-end: JWT login, Allergy Guard 409 block, safe prescription PDF + public QR verify, and Sana AI")
    void fullClinicalWorkflowIntegrationTest() throws Exception {
        String patientToken = loginAndGetToken("patient@test.sana", "Patient123!");
        String doctorToken = loginAndGetToken("doctor@test.sana", "Doctor123!");

        // 1. Patient cannot access admin endpoint (RBAC 403)
        mockMvc.perform(get("/api/v1/admin/stats").header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isForbidden());

        // 2. Doctor tries to prescribe Amoxicillin -> Allergy Guard blocks with 409 Conflict
        mockMvc.perform(post("/api/v1/prescriptions")
                .header("Authorization", "Bearer " + doctorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "patientId", patient.getId(),
                    "documentType", "PRESCRIPTION",
                    "medicationName", "Аугментин 875 мг",
                    "activeIngredient", "Amoxicillin"
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("ALLERGY_CONFLICT"))
            .andExpect(jsonPath("$.details.patientAllergy").value("Пенициллин"));

        // 3. Doctor prescribes safe Azithromycin -> 201 Created
        MvcResult rxRes = mockMvc.perform(post("/api/v1/prescriptions")
                .header("Authorization", "Bearer " + doctorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "patientId", patient.getId(),
                    "documentType", "PRESCRIPTION",
                    "medicationName", "Азитромицин 500 мг",
                    "activeIngredient", "Azithromycin",
                    "dosage", "500 мг",
                    "frequency", "1 раз в день",
                    "durationDays", 3
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.verificationCode").isNotEmpty())
            .andReturn();

        JsonNode rxJson = objectMapper.readTree(rxRes.getResponse().getContentAsString());
        long rxId = rxJson.get("id").asLong();
        String code = rxJson.get("verificationCode").asText();

        // 4. Download generated PDF with QR code
        byte[] pdfBytes = mockMvc.perform(get("/api/v1/prescriptions/" + rxId + "/pdf")
                .header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(1500);

        // 5. Public QR Verification without auth token
        mockMvc.perform(get("/api/v1/verify/" + code))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valid").value(true))
            .andExpect(jsonPath("$.medicationName").value("Азитромицин 500 мг"));

        // 6. Sana AI Chat returns recommendations + matched doctors
        mockMvc.perform(post("/api/v1/ai/chat")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "message", "Температура 38 и кашель второй день",
                    "language", "ru"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.urgencyLevel").exists())
            .andExpect(jsonPath("$.recommendedDoctors[0].doctorId").value(doctor.getId()));
    }
}
