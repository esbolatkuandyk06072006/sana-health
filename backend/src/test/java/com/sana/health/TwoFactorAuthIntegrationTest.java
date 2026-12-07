package com.sana.health;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.entity.Role;
import com.sana.health.entity.User;
import com.sana.health.repository.*;
import com.sana.health.service.TwoFactorAuthService;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TwoFactorAuthIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DoctorProfileRepository doctorProfileRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private AllergyRepository allergyRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private PrescriptionRepository prescriptionRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AiChatMessageRepository aiChatMessageRepository;
    @Autowired private LabResultRepository labResultRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private TwoFactorAuthService twoFactorAuthService;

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

        userRepository.save(new User(
            "twofa@test.sana",
            passwordEncoder.encode("Secret123!"),
            "Алихан 2FA",
            "+77070000000",
            Role.PATIENT,
            null
        ));
    }

    @Test
    @DisplayName("Full 2FA lifecycle: setup QR, enable TOTP, block login without 2FA & block tempToken on API, login via TOTP and backup code, disable 2FA")
    void fullTwoFactorLifecycleIntegrationTest() throws Exception {
        // 1. Standard login when 2FA is disabled issues full access token
        MvcResult initialLogin = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "twofa@test.sana", "password", "Secret123!"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiresTwoFactor").value(false))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.user.twoFactorEnabled").value(false))
            .andReturn();

        String accessToken = objectMapper.readTree(initialLogin.getResponse().getContentAsString())
            .get("accessToken").asText();

        // 2. Status reports 2FA disabled
        mockMvc.perform(get("/api/v1/auth/2fa/status")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false))
            .andExpect(jsonPath("$.remainingBackupCodes").value(0));

        // 3. Setup generates Base32 key, otpauthUri and Base64 QR PNG (still not enabled!)
        MvcResult setupRes = mockMvc.perform(post("/api/v1/auth/2fa/setup")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.manualKey").isNotEmpty())
            .andExpect(jsonPath("$.qrCodeBase64").isNotEmpty())
            .andExpect(jsonPath("$.otpauthUri").isNotEmpty())
            .andReturn();

        JsonNode setupJson = objectMapper.readTree(setupRes.getResponse().getContentAsString());
        String manualKey = setupJson.get("manualKey").asText();
        assertThat(setupJson.get("otpauthUri").asText())
            .isEqualTo("otpauth://totp/Sana:twofa@test.sana?secret=" + manualKey + "&issuer=Sana");
        assertThat(setupJson.get("qrCodeBase64").asText()).startsWith("data:image/png;base64,");

        mockMvc.perform(get("/api/v1/auth/2fa/status")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));

        // 4. Enable rejects invalid TOTP code
        mockMvc.perform(post("/api/v1/auth/2fa/enable")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("code", "000000"))))
            .andExpect(status().isBadRequest());

        // 5. Enable succeeds with valid TOTP code and returns 6 XXXX-XXXX backup codes
        String validCode = twoFactorAuthService.generateCurrentTotpCode(manualKey);
        MvcResult enableRes = mockMvc.perform(post("/api/v1/auth/2fa/enable")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("code", validCode))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(true))
            .andExpect(jsonPath("$.backupCodes.length()").value(6))
            .andReturn();

        List<String> backupCodes = new ArrayList<>();
        objectMapper.readTree(enableRes.getResponse().getContentAsString())
            .get("backupCodes")
            .forEach(node -> backupCodes.add(node.asText()));
        assertThat(backupCodes).allMatch(c -> c.matches("^[A-Z2-9]{4}-[A-Z2-9]{4}$"));

        // 6. Login now returns requiresTwoFactor=true and tempToken (NO main accessToken!)
        MvcResult twoFaLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "twofa@test.sana", "password", "Secret123!"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiresTwoFactor").value(true))
            .andExpect(jsonPath("$.tempToken").isNotEmpty())
            .andExpect(jsonPath("$.accessToken").doesNotExist())
            .andReturn();

        String tempToken = objectMapper.readTree(twoFaLoginRes.getResponse().getContentAsString())
            .get("tempToken").asText();

        // 7. tempToken MUST NOT grant access to regular protected endpoints
        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + tempToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/auth/2fa/status")
                .header("Authorization", "Bearer " + tempToken))
            .andExpect(status().isForbidden());

        // 8. verify-2fa rejects wrong code
        mockMvc.perform(post("/api/v1/auth/verify-2fa")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("tempToken", tempToken, "code", "999999"))))
            .andExpect(status().isBadRequest());

        // 9. verify-2fa succeeds with valid TOTP code and returns full accessToken
        String loginTotp = twoFactorAuthService.generateCurrentTotpCode(manualKey);
        MvcResult verifiedRes = mockMvc.perform(post("/api/v1/auth/verify-2fa")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("tempToken", tempToken, "code", loginTotp))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiresTwoFactor").value(false))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.user.twoFactorEnabled").value(true))
            .andReturn();

        String fullToken = objectMapper.readTree(verifiedRes.getResponse().getContentAsString())
            .get("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + fullToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("twofa@test.sana"))
            .andExpect(jsonPath("$.twoFactorEnabled").value(true));

        // 10. verify-2fa succeeds with single-use backup code, decrements remaining count, and blocks reuse
        String firstBackup = backupCodes.get(0);
        mockMvc.perform(post("/api/v1/auth/verify-2fa")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("tempToken", tempToken, "code", firstBackup))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty());

        mockMvc.perform(get("/api/v1/auth/2fa/status")
                .header("Authorization", "Bearer " + fullToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(true))
            .andExpect(jsonPath("$.remainingBackupCodes").value(5));

        // Reusing the consumed backup code fails
        mockMvc.perform(post("/api/v1/auth/verify-2fa")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("tempToken", tempToken, "code", firstBackup))))
            .andExpect(status().isBadRequest());

        // 11. Disable rejects wrong credentials, succeeds with valid TOTP code, and clears 2FA state
        mockMvc.perform(post("/api/v1/auth/2fa/disable")
                .header("Authorization", "Bearer " + fullToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("password", "WrongPass", "code", "000000"))))
            .andExpect(status().isBadRequest());

        String disableTotp = twoFactorAuthService.generateCurrentTotpCode(manualKey);
        mockMvc.perform(post("/api/v1/auth/2fa/disable")
                .header("Authorization", "Bearer " + fullToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("code", disableTotp))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));

        User updated = userRepository.findByEmailIgnoreCase("twofa@test.sana").orElseThrow();
        assertThat(updated.isTwoFactorEnabled()).isFalse();
        assertThat(updated.getTwoFactorSecret()).isNull();
        assertThat(updated.getBackupCodes()).isNull();

        // 12. Login works directly again without 2FA
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "twofa@test.sana", "password", "Secret123!"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiresTwoFactor").value(false))
            .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
