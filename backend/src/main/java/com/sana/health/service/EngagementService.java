package com.sana.health.service;

import com.sana.health.dto.PlatformDtos.*;
import com.sana.health.entity.*;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class EngagementService {

    private final UserRepository userRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final SurveyResponseRepository surveyResponseRepository;
    private final FavoriteItemRepository favoriteItemRepository;
    private final MessengerMessageRepository messengerMessageRepository;

    public EngagementService(
        UserRepository userRepository,
        MedicalRecordRepository medicalRecordRepository,
        SupportTicketRepository supportTicketRepository,
        SurveyResponseRepository surveyResponseRepository,
        FavoriteItemRepository favoriteItemRepository,
        MessengerMessageRepository messengerMessageRepository
    ) {
        this.userRepository = userRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.surveyResponseRepository = surveyResponseRepository;
        this.favoriteItemRepository = favoriteItemRepository;
        this.messengerMessageRepository = messengerMessageRepository;
    }

    public ExtendedProfileDto getProfile(Long userId) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        Optional<MedicalRecord> mr = medicalRecordRepository.findByPatientId(userId);
        return new ExtendedProfileDto(
            u.getId(), u.getIin(), u.getEmail(), u.getFullName(), u.getPhone(),
            u.getCity(), u.getAttachedClinic(), u.getOsmsStatus(),
            u.getBirthDate(), u.getGender(),
            mr.map(MedicalRecord::getBloodType).orElse("Не указана"),
            mr.map(MedicalRecord::getEmergencyContact).orElse(""),
            u.getFamilyMembersJson(),
            u.isTwoFactorEnabled()
        );
    }

    @Transactional
    public ExtendedProfileDto updateProfile(Long userId, UpdateExtendedProfileRequest req) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        u.setFullName(req.fullName().trim());
        if (req.phone() != null) u.setPhone(req.phone().trim());
        if (req.city() != null && !req.city().isBlank()) u.setCity(req.city().trim());
        if (req.familyMembersJson() != null) u.setFamilyMembersJson(req.familyMembersJson());
        userRepository.save(u);

        medicalRecordRepository.findByPatientId(userId).ifPresent(mr -> {
            if (req.bloodType() != null && !req.bloodType().isBlank()) {
                mr.setBloodType(req.bloodType().trim());
            }
            if (req.emergencyContact() != null) {
                mr.setEmergencyContact(req.emergencyContact().trim());
            }
            medicalRecordRepository.save(mr);
        });
        return getProfile(userId);
    }

    // --- Support Tickets ---
    @Transactional
    public SupportTicketDto createTicket(Long userId, SupportTicketRequest req) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        SupportTicket saved = supportTicketRepository.save(
            new SupportTicket(u, req.subject().trim(), req.message().trim())
        );
        return toTicketDto(saved);
    }

    public List<SupportTicketDto> getMyTickets(Long userId) {
        return supportTicketRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(this::toTicketDto).toList();
    }

    // --- Surveys ---
    @Transactional
    public SurveyResponseDto submitSurvey(Long userId, SurveySubmitRequest req) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        SurveyResponse saved = surveyResponseRepository.save(
            new SurveyResponse(u, req.surveyKey().trim(), req.rating(), req.comment() != null ? req.comment().trim() : "")
        );
        return toSurveyDto(saved);
    }

    public List<SurveyResponseDto> getMySurveys(Long userId) {
        return surveyResponseRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(this::toSurveyDto).toList();
    }

    // --- Favorites ---
    public List<FavoriteDto> getMyFavorites(Long userId) {
        return favoriteItemRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(this::toFavDto).toList();
    }

    @Transactional
    public FavoriteDto addFavorite(Long userId, FavoriteRequest req) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        Optional<FavoriteItem> existing = favoriteItemRepository.findByUserIdAndItemTypeAndItemId(
            userId, req.itemType().toUpperCase(), req.itemId()
        );
        if (existing.isPresent()) {
            return toFavDto(existing.get());
        }
        FavoriteItem saved = favoriteItemRepository.save(
            new FavoriteItem(u, req.itemType().toUpperCase(), req.itemId(), req.title().trim(), req.subtitle())
        );
        return toFavDto(saved);
    }

    @Transactional
    public void removeFavorite(Long userId, Long favoriteId) {
        FavoriteItem item = favoriteItemRepository.findById(favoriteId)
            .orElseThrow(() -> new ResourceNotFoundException("Элемент не найден в избранном."));
        if (!item.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Нет доступа к чужому избранному.");
        }
        favoriteItemRepository.delete(item);
    }

    // --- Messenger ---
    public List<MessengerMessageDto> getMessages(Long userId) {
        List<MessengerMessage> msgs = messengerMessageRepository.findByPatientIdOrderByCreatedAtAsc(userId);
        if (msgs.isEmpty()) {
            User u = userRepository.findById(userId).orElse(null);
            if (u != null) {
                MessengerMessage welcome = messengerMessageRepository.save(new MessengerMessage(
                    u,
                    "Регистратура клиники Sana",
                    "CLINIC",
                    "Здравствуйте, " + u.getFullName() + "! Это защищённый мессенджер клиники Sana. Здесь можно уточнить детали записи, подготовки к анализам или связаться с вашим лечащим врачом."
                ));
                return List.of(toMsgDto(welcome));
            }
        }
        return msgs.stream().map(this::toMsgDto).toList();
    }

    @Transactional
    public List<MessengerMessageDto> sendMessage(Long userId, MessengerSendRequest req) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        messengerMessageRepository.save(new MessengerMessage(u, u.getFullName(), "PATIENT", req.content().trim()));
        messengerMessageRepository.save(new MessengerMessage(
            u,
            "Дежурный координатор Sana",
            "CLINIC",
            "Спасибо за обращение! Мы передали ваше сообщение дежурному врачу вашей клиники в г. " + u.getCity()
                + ". Обычно ответ приходит в течение 5–10 минут. Для срочного разбора симптомов вы также можете написать Бэймаксу AI."
        ));
        return messengerMessageRepository.findByPatientIdOrderByCreatedAtAsc(userId)
            .stream().map(this::toMsgDto).toList();
    }

    private SupportTicketDto toTicketDto(SupportTicket t) {
        return new SupportTicketDto(t.getId(), t.getSubject(), t.getMessage(), t.getStatus(), t.getCreatedAt());
    }

    private SurveyResponseDto toSurveyDto(SurveyResponse s) {
        return new SurveyResponseDto(s.getId(), s.getSurveyKey(), s.getRating(), s.getComment(), s.getCreatedAt());
    }

    private FavoriteDto toFavDto(FavoriteItem f) {
        return new FavoriteDto(f.getId(), f.getItemType(), f.getItemId(), f.getTitle(), f.getSubtitle(), f.getCreatedAt());
    }

    private MessengerMessageDto toMsgDto(MessengerMessage m) {
        return new MessengerMessageDto(m.getId(), m.getSenderName(), m.getSenderRole(), m.getContent(), m.getCreatedAt());
    }
}
