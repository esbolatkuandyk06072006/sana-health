package com.sana.health.dto;

import com.sana.health.entity.UrgencyLevel;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public final class AiDtos {

    private AiDtos() {}

    public record AiChatRequest(
        @NotBlank String message,
        String language,
        String city
    ) {
        public AiChatRequest(String message, String language) {
            this(message, language, null);
        }
    }

    public record AiRecommendedDoctorDto(
        Long doctorId,
        String fullName,
        String specialty,
        String specialtyRu,
        String specialtyKk,
        String avatarUrl,
        String roomNumber,
        double rating,
        int consultationFee,
        String nextAvailableDate,
        String nextAvailableTime,
        String city,
        String clinicName
    ) {}

    public record AiChatMessageDto(
        Long id,
        String senderRole,
        String content,
        UrgencyLevel urgencyLevel,
        String recommendedSpecialty,
        String strategyUsed,
        List<AiRecommendedDoctorDto> recommendedDoctors,
        Instant createdAt
    ) {}
}
