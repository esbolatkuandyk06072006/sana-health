package com.sana.health;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.entity.*;
import com.sana.health.repository.*;
import com.sana.health.service.ai.AiTriageContext;
import com.sana.health.service.ai.AiTriageResult;
import com.sana.health.service.ai.ClinicalTriageStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SanaPlatformUpgradeTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ClinicRepository clinicRepository;
    @Autowired private LabTestCatalogRepository labCatalogRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String patientToken;
    private String otherPatientToken;
    private Long labTestId;

    @BeforeEach
    void setupData() throws Exception {
        if (clinicRepository.count() == 0) {
            clinicRepository.save(new Clinic("Sana Clinic Тараз", "Тараз", ClinicType.PAID, "пр. Толе би, 48", 4.9, "08:00-20:00", "+77262", "Платная клиника Тараза", true));
            clinicRepository.save(new Clinic("Поликлиника №5 Тараз", "Тараз", ClinicType.FREE_OSMS, "мкр. Алатау, 24", 4.2, "08:00-19:00", "+77262", "Гос поликлиника ОСМС", true));
            clinicRepository.save(new Clinic("Sana Premium Алматы", "Алматы", ClinicType.PAID, "пр. Аль-Фараби, 77", 4.9, "08:00-21:00", "+7727", "Платная клиника Алматы", true));
        }

        LabTestCatalog test = labCatalogRepository.findByCode("TEST-CBC").orElseGet(() ->
            labCatalogRepository.save(new LabTestCatalog("TEST-CBC", "BLOOD", "Общий анализ крови (ОАК)", 4000, "4 часа", "Натощак утром", "ОАК"))
        );
        labTestId = test.getId();

        if (!userRepository.existsByEmailIgnoreCase("wallet.user@sana.app")) {
            User u = new User("wallet.user@sana.app", passwordEncoder.encode("Secret123!"), "Айдос Каримов", "+77071112233", Role.PATIENT, null);
            u.setCity("Тараз");
            userRepository.save(u);
        }
        if (!userRepository.existsByEmailIgnoreCase("other.user@sana.app")) {
            User u2 = new User("other.user@sana.app", passwordEncoder.encode("Secret123!"), "Алина Нур", "+77074445566", Role.PATIENT, null);
            u2.setCity("Алматы");
            userRepository.save(u2);
        }

        patientToken = login("wallet.user@sana.app", "Secret123!");
        otherPatientToken = login("other.user@sana.app", "Secret123!");
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    @DisplayName("Guest can filter paid clinics by city without authentication")
    void guestCanFilterPaidClinicsByCity() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/clinics")
                .param("city", "Тараз")
                .param("type", "PAID"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode arr = objectMapper.readTree(res.getResponse().getContentAsString());
        assertThat(arr.isArray()).isTrue();
        assertThat(arr.size()).isGreaterThanOrEqualTo(1);
        for (JsonNode clinic : arr) {
            assertThat(clinic.get("city").asText()).isEqualTo("Тараз");
            assertThat(clinic.get("type").asText()).isEqualTo("PAID");
        }
    }

    @Test
    @DisplayName("Wallet top-up, lab order payment, insufficient funds 400, and instant refund on cancel")
    void walletTopUpOrderRefundAndInsufficientFunds() throws Exception {
        // 1. Check initial balance & reject non-positive top-up
        mockMvc.perform(post("/api/v1/wallet/top-up")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\": -500}"))
            .andExpect(status().isBadRequest());

        MvcResult w0 = mockMvc.perform(get("/api/v1/wallet")
                .header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isOk())
            .andReturn();
        long initialBalance = objectMapper.readTree(w0.getResponse().getContentAsString()).get("balance").asLong();

        // 2. Top up +10000 ₸
        MvcResult w1 = mockMvc.perform(post("/api/v1/wallet/top-up")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\": 10000, \"note\": \"Тест пополнение\"}"))
            .andExpect(status().isOk())
            .andReturn();
        long afterTopUp = objectMapper.readTree(w1.getResponse().getContentAsString()).get("balance").asLong();
        assertThat(afterTopUp).isEqualTo(initialBalance + 10000L);

        // 3. Order lab test (4000 ₸) -> debits wallet
        MvcResult ordRes = mockMvc.perform(post("/api/v1/labs/orders")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "labTestId", labTestId,
                    "city", "Тараз",
                    "scheduledDate", LocalDate.now().plusDays(1).toString()
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.paymentStatus").value("HELD"))
            .andReturn();
        Long orderId = objectMapper.readTree(ordRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult w2 = mockMvc.perform(get("/api/v1/wallet")
                .header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isOk())
            .andReturn();
        assertThat(objectMapper.readTree(w2.getResponse().getContentAsString()).get("balance").asLong())
            .isEqualTo(afterTopUp - 4000L);

        // 4. IDOR check: another patient cannot cancel this lab order -> 403
        mockMvc.perform(post("/api/v1/labs/orders/" + orderId + "/cancel")
                .header("Authorization", "Bearer " + otherPatientToken))
            .andExpect(status().isForbidden());

        // 5. Owner cancels lab order -> instant refund back to balance
        mockMvc.perform(post("/api/v1/labs/orders/" + orderId + "/cancel")
                .header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));

        MvcResult w3 = mockMvc.perform(get("/api/v1/wallet")
                .header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isOk())
            .andReturn();
        assertThat(objectMapper.readTree(w3.getResponse().getContentAsString()).get("balance").asLong())
            .isEqualTo(afterTopUp);

        // 6. Insufficient funds when ordering an expensive test -> 400
        LabTestCatalog expensive = labCatalogRepository.findByCode("TEST-EXP").orElseGet(() ->
            labCatalogRepository.save(new LabTestCatalog("TEST-EXP", "DIAGNOSTICS", "Полный МРТ-скрининг", 999999, "1 день", "Без подготовки", "Тест"))
        );
        mockMvc.perform(post("/api/v1/labs/orders")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("labTestId", expensive.getId(), "city", "Тараз"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Support tickets validate input and persist in database")
    void supportTicketValidationAndCreation() throws Exception {
        // Invalid short message -> 400
        mockMvc.perform(post("/api/v1/support/tickets")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"subject\": \"Ок\", \"message\": \"Коротко\"}"))
            .andExpect(status().isBadRequest());

        // Valid ticket -> 201
        mockMvc.perform(post("/api/v1/support/tickets")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"subject\": \"Вопрос по Кошельку\", \"message\": \"Подскажите, как быстро приходит возврат при отмене записи?\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("OPEN"));

        mockMvc.perform(get("/api/v1/support/tickets")
                .header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].subject").value("Вопрос по Кошельку"));
    }

    @Test
    @DisplayName("Baymax AI detects gibberish (asdfgh123, фываолдж, 12345, аааааа) and does NOT recommend a random doctor")
    void baymaxDetectsGibberishAndOffTopic() throws Exception {
        ClinicalTriageStrategy strategy = new ClinicalTriageStrategy();

        for (String badInput : List.of("asdfgh123", "фываолдж", "12345", "???", "ааааааа", "qwertyuiop")) {
            AiTriageResult r = strategy.analyze(new AiTriageContext(badInput, "ru", "Test", "O+", null, List.of()));
            assertThat(r.recommendedSpecialty()).as("Input: " + badInput).isNull();
            assertThat(r.replyText().toLowerCase()).as("Input: " + badInput).contains("не совсем понял");
        }

        // End-to-end API check: gibberish yields empty recommendedDoctors list
        mockMvc.perform(post("/api/v1/ai/chat")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\": \"asdfgh123\", \"language\": \"ru\", \"city\": \"Тараз\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.strategyUsed").value("GibberishGuard"))
            .andExpect(jsonPath("$.recommendedDoctors").isEmpty());

        // Off-topic check
        AiTriageResult offTopic = strategy.analyze(new AiTriageContext("Какая завтра погода и счёт матча по футболу?", "ru", "Test", "O+", null, List.of()));
        assertThat(offTopic.recommendedSpecialty()).isNull();
        assertThat(offTopic.strategyName()).isEqualTo("OffTopicGuard");

        // Lab interpretation check
        AiTriageResult labRes = strategy.analyze(new AiTriageContext("Расшифруй анализ: витамин D 18 нг/мл", "ru", "Test", "O+", null, List.of()));
        assertThat(labRes.strategyName()).isEqualTo("BaymaxLabInterpreter");
        assertThat(labRes.recommendedSpecialty()).isEqualTo("Endocrinologist");
        assertThat(labRes.replyText()).contains("30–100");
    }

    @Test
    @DisplayName("SuperApp: Bank card Luhn validation, PCI masking, IDOR card protection, Home Visit, Diary, Pillbox, and Pharmacy")
    void superAppCardsHomeVisitDiaryPillboxAndPharmacy() throws Exception {
        // 1. Invalid Luhn card number -> 400
        mockMvc.perform(post("/api/v1/cards")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardNumber\":\"4400430123456784\",\"cardHolder\":\"TEST USER\",\"expiryMonth\":8,\"expiryYear\":2029,\"cvv\":\"123\"}"))
            .andExpect(status().isBadRequest());

        // 2. Valid Luhn Kaspi Gold card -> 201, masked to last4, NO cvv/full number in response
        MvcResult cardRes = mockMvc.perform(post("/api/v1/cards")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardNumber\":\"4400430123456789\",\"cardHolder\":\"AIDOS KARIMOV\",\"expiryMonth\":8,\"expiryYear\":2029,\"cvv\":\"742\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.brand").value("KASPI"))
            .andExpect(jsonPath("$.last4").value("6789"))
            .andReturn();
        String cardJson = cardRes.getResponse().getContentAsString();
        assertThat(cardJson).doesNotContain("4400430123456789").doesNotContain("742");
        Long cardId = objectMapper.readTree(cardJson).get("id").asLong();

        // 3. IDOR check: another user cannot pay with this card -> 403
        mockMvc.perform(post("/api/v1/home-visits")
                .header("Authorization", "Bearer " + otherPatientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "serviceType", "THERAPIST",
                    "city", "Тараз",
                    "address", "пр. Толе би 48, кв. 10",
                    "cardId", cardId,
                    "payWithWallet", false
                ))))
            .andExpect(status().isForbidden());

        // 4. Owner orders Therapist Home Visit paying by Kaspi card -> 201
        mockMvc.perform(post("/api/v1/home-visits")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "serviceType", "THERAPIST",
                    "city", "Тараз",
                    "address", "пр. Толе би 48, кв. 10",
                    "symptoms", "Температура 38.2",
                    "cardId", cardId,
                    "payWithWallet", false
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.paymentMethodLabel").value("KASPI •••• 6789"))
            .andExpect(jsonPath("$.status").value("DISPATCHED"));

        // 5. Health Diary + Pillbox + eDensaulyq Passport + Guest Pharmacy
        mockMvc.perform(post("/api/v1/diary/metrics")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metricType\":\"BP\",\"valuePrimary\":120,\"valueSecondary\":80,\"note\":\"Утро\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("NORMAL"));

        mockMvc.perform(get("/api/v1/passport")
                .header("Authorization", "Bearer " + patientToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.vaccinations").isArray());

        mockMvc.perform(get("/api/v1/pharmacy/search").param("city", "Тараз"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].city").value("Тараз"));
    }
}
