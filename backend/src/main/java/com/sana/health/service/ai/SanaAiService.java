package com.sana.health.service.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.dto.AiDtos.*;
import com.sana.health.dto.ClinicalDtos.TimeSlotDto;
import com.sana.health.entity.*;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.repository.*;
import com.sana.health.service.DoctorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class SanaAiService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final List<AiTriageStrategy> strategies;
    private final AiChatMessageRepository chatRepository;
    private final UserRepository userRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final DoctorService doctorService;
    private final ObjectMapper objectMapper;

    public SanaAiService(
        List<AiTriageStrategy> strategies,
        AiChatMessageRepository chatRepository,
        UserRepository userRepository,
        MedicalRecordRepository medicalRecordRepository,
        DoctorProfileRepository doctorProfileRepository,
        DoctorService doctorService,
        ObjectMapper objectMapper
    ) {
        this.strategies = strategies.stream()
            .sorted(Comparator.comparingInt(AiTriageStrategy::priority).reversed())
            .toList();
        this.chatRepository = chatRepository;
        this.userRepository = userRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.doctorService = doctorService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AiChatMessageDto chat(Long userId, AiChatRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));

        // Save USER message
        AiChatMessage userMsg = new AiChatMessage();
        userMsg.setUser(user);
        userMsg.setSenderRole("USER");
        userMsg.setContent(req.message().trim());
        chatRepository.save(userMsg);

        // Gather EMR context
        Optional<MedicalRecord> mrOpt = medicalRecordRepository.findByPatientId(userId);
        List<String> allergies = mrOpt.map(mr -> mr.getAllergies().stream()
            .map(a -> a.getSubstance() + " (" + a.getActiveIngredient() + ")")
            .toList()).orElse(List.of());

        AiTriageContext context = new AiTriageContext(
            req.message().trim(),
            req.language() != null ? req.language() : user.getPreferredLanguage(),
            user.getFullName(),
            mrOpt.map(MedicalRecord::getBloodType).orElse("Не указана"),
            mrOpt.map(MedicalRecord::getChronicConditions).orElse(null),
            allergies
        );

        // Execute Strategy chain (ExternalLlmStrategy first if configured, else ClinicalTriageStrategy)
        AiTriageResult triage = null;
        for (AiTriageStrategy strategy : strategies) {
            if (strategy.isAvailable()) {
                triage = strategy.analyze(context);
                if (triage != null) break;
            }
        }
        if (triage == null) {
            throw new IllegalStateException("No AI triage strategy available");
        }

        // Match real doctors from DB (prioritizing selected city) — empty if gibberish/off-topic/greeting!
        String preferredCity = (req.city() != null && !req.city().isBlank()) ? req.city().trim() : user.getCity();
        List<AiRecommendedDoctorDto> recommendedDoctors = findRecommendedDoctors(triage.recommendedSpecialty(), preferredCity);

        AiChatMessage assistantMsg = new AiChatMessage();
        assistantMsg.setUser(user);
        assistantMsg.setSenderRole("ASSISTANT");
        assistantMsg.setContent(triage.replyText());
        assistantMsg.setUrgencyLevel(triage.urgencyLevel());
        assistantMsg.setRecommendedSpecialty(triage.recommendedSpecialty());
        assistantMsg.setStrategyUsed(triage.strategyName());
        assistantMsg.setRecommendedDoctorsJson(serializeDoctors(recommendedDoctors));

        AiChatMessage saved = chatRepository.save(assistantMsg);
        return toDto(saved, recommendedDoctors);
    }

    public List<AiChatMessageDto> getHistory(Long userId) {
        return chatRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
            .map(m -> toDto(m, deserializeDoctors(m.getRecommendedDoctorsJson())))
            .toList();
    }

    @Transactional
    public void clearHistory(Long userId) {
        chatRepository.deleteByUserId(userId);
    }

    private List<AiRecommendedDoctorDto> findRecommendedDoctors(String specialty, String city) {
        if (specialty == null || specialty.isBlank()) {
            return List.of();
        }
        List<DoctorProfile> docs = doctorProfileRepository.findBySpecialtyIgnoreCaseOrderByRatingDesc(specialty);
        if (docs.isEmpty()) {
            docs = doctorProfileRepository.findBySpecialtyIgnoreCaseOrderByRatingDesc("Therapist");
        }
        if (docs.isEmpty()) {
            docs = doctorProfileRepository.findByAvailableTrueOrderByRatingDesc();
        }
        // Prioritize doctors in the selected city
        if (city != null && !city.isBlank()) {
            String targetCity = city.trim();
            List<DoctorProfile> cityDocs = docs.stream()
                .filter(d -> d.getCity().equalsIgnoreCase(targetCity))
                .toList();
            if (!cityDocs.isEmpty()) {
                docs = cityDocs;
            }
        }
        // Also add a Therapist as a secondary option if only 1 specialist found
        if (docs.size() == 1 && !"Therapist".equalsIgnoreCase(specialty)) {
            List<DoctorProfile> therapists = doctorProfileRepository.findBySpecialtyIgnoreCaseOrderByRatingDesc("Therapist");
            if (!therapists.isEmpty()) {
                DoctorProfile second = therapists.stream()
                    .filter(d -> city == null || d.getCity().equalsIgnoreCase(city))
                    .findFirst()
                    .orElse(therapists.get(0));
                docs = List.of(docs.get(0), second);
            }
        }

        return docs.stream().limit(3).map(doc -> {
            Optional<TimeSlotDto> slot = doctorService.findNearestAvailableSlot(doc);
            String date = slot.map(s -> s.date().toString()).orElse(LocalDate.now().plusDays(1).toString());
            String time = slot.map(s -> s.startTime().format(TIME_FMT)).orElse("09:00");
            return new AiRecommendedDoctorDto(
                doc.getId(),
                doc.getUser().getFullName(),
                doc.getSpecialty(),
                doc.getSpecialtyRu(),
                doc.getSpecialtyKk(),
                doc.getUser().getAvatarUrl(),
                doc.getRoomNumber(),
                doc.getRating(),
                doc.getConsultationFee(),
                date,
                time,
                doc.getCity(),
                doc.getClinic() != null ? doc.getClinic().getName() : "Клиника Sana"
            );
        }).toList();
    }

    private AiChatMessageDto toDto(AiChatMessage msg, List<AiRecommendedDoctorDto> docs) {
        return new AiChatMessageDto(
            msg.getId(),
            msg.getSenderRole(),
            msg.getContent(),
            msg.getUrgencyLevel(),
            msg.getRecommendedSpecialty(),
            msg.getStrategyUsed(),
            docs,
            msg.getCreatedAt()
        );
    }

    private String serializeDoctors(List<AiRecommendedDoctorDto> docs) {
        try {
            return objectMapper.writeValueAsString(docs);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<AiRecommendedDoctorDto> deserializeDoctors(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
