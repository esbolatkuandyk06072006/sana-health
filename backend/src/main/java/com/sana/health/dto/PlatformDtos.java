package com.sana.health.dto;

import com.sana.health.entity.ClinicType;
import com.sana.health.entity.WalletTransactionType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PlatformDtos {

    private PlatformDtos() {}

    public record ClinicDto(
        Long id,
        String name,
        String city,
        ClinicType type,
        String address,
        double rating,
        String workingHours,
        String phone,
        String description,
        boolean labAvailable
    ) {}

    public record WalletTransactionDto(
        Long id,
        WalletTransactionType type,
        long amount,
        String description,
        String referenceCode,
        Instant createdAt
    ) {}

    public record WalletDto(
        Long id,
        long balance,
        String currency,
        Instant updatedAt,
        List<WalletTransactionDto> transactions
    ) {}

    public record TopUpWalletRequest(
        @Positive(message = "Сумма пополнения должна быть больше 0")
        long amount,
        String note
    ) {}

    public record LabTestDto(
        Long id,
        String code,
        String category,
        String name,
        int price,
        String turnaroundTime,
        String preparation,
        String description
    ) {}

    public record CreateLabOrderRequest(
        @NotNull Long labTestId,
        Long clinicId,
        String city,
        LocalDate scheduledDate,
        Long cardId
    ) {
        public CreateLabOrderRequest(Long labTestId, Long clinicId, String city, LocalDate scheduledDate) {
            this(labTestId, clinicId, city, scheduledDate, null);
        }
    }

    public record LabOrderDto(
        Long id,
        Long labTestId,
        String labTestCode,
        String labTestName,
        String category,
        Long clinicId,
        String clinicName,
        String city,
        int price,
        String status,
        String paymentStatus,
        String verificationCode,
        LocalDate scheduledDate,
        Instant createdAt
    ) {}

    public record DisputeVisitRequest(
        @NotBlank(message = "Укажите причину жалобы")
        @Size(min = 5, max = 500)
        String reason
    ) {}

    public record SupportTicketRequest(
        @NotBlank(message = "Укажите тему обращения")
        @Size(min = 3, max = 180)
        String subject,
        @NotBlank(message = "Опишите проблему")
        @Size(min = 10, max = 2000)
        String message
    ) {}

    public record SupportTicketDto(
        Long id,
        String subject,
        String message,
        String status,
        Instant createdAt
    ) {}

    public record SurveySubmitRequest(
        @NotBlank String surveyKey,
        @Min(1) @Max(5) int rating,
        @Size(max = 800) String comment
    ) {}

    public record SurveyResponseDto(
        Long id,
        String surveyKey,
        int rating,
        String comment,
        Instant createdAt
    ) {}

    public record FavoriteRequest(
        @NotBlank String itemType,
        @NotNull Long itemId,
        @NotBlank String title,
        String subtitle
    ) {}

    public record FavoriteDto(
        Long id,
        String itemType,
        Long itemId,
        String title,
        String subtitle,
        Instant createdAt
    ) {}

    public record MessengerSendRequest(
        @NotBlank @Size(min = 1, max = 1500) String content
    ) {}

    public record MessengerMessageDto(
        Long id,
        String senderName,
        String senderRole,
        String content,
        Instant createdAt
    ) {}

    public record ExtendedProfileDto(
        Long id,
        String iin,
        String email,
        String fullName,
        String phone,
        String city,
        String attachedClinic,
        String osmsStatus,
        LocalDate birthDate,
        String gender,
        String bloodType,
        String emergencyContact,
        String familyMembersJson,
        boolean twoFactorEnabled
    ) {}

    public record UpdateExtendedProfileRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        String phone,
        String city,
        String bloodType,
        String emergencyContact,
        String familyMembersJson
    ) {}
}
