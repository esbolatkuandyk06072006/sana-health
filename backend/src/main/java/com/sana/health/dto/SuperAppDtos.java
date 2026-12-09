package com.sana.health.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class SuperAppDtos {

    private SuperAppDtos() {}

    public record AddCardRequest(
        @NotBlank(message = "Введите 16-значный номер карты")
        String cardNumber,
        @NotBlank(message = "Введите имя владельца карты")
        @Size(min = 2, max = 100)
        String cardHolder,
        @Min(1) @Max(12) int expiryMonth,
        @Min(2025) @Max(2045) int expiryYear,
        @NotBlank @Pattern(regexp = "\\d{3,4}", message = "CVV должен содержать 3 или 4 цифры")
        String cvv,
        String bankName // optional hint: KASPI, HALYK, FREEDOM, VISA, MASTERCARD
    ) {}

    public record PaymentCardDto(
        Long id,
        String brand,
        String last4,
        String cardHolder,
        int expiryMonth,
        int expiryYear,
        boolean isDefault,
        Instant createdAt
    ) {}

    public record CreateHealthMetricRequest(
        @NotBlank String metricType, // BP, PULSE, TEMP, GLUCOSE, WEIGHT
        @NotNull Double valuePrimary,
        Double valueSecondary,
        String note
    ) {}

    public record HealthMetricDto(
        Long id,
        String metricType,
        double valuePrimary,
        Double valueSecondary,
        String unit,
        String status, // NORMAL, ELEVATED, LOW
        String note,
        Instant recordedAt
    ) {}

    public record CreateHomeVisitRequest(
        @NotBlank String serviceType, // THERAPIST, PEDIATRICIAN, NURSE_LAB, NURSE_IV
        @NotBlank String city,
        @NotBlank @Size(min = 5, max = 260) String address,
        String symptoms,
        Long cardId,
        boolean payWithWallet
    ) {}

    public record HomeVisitDto(
        Long id,
        String serviceType,
        String serviceTitle,
        String city,
        String address,
        String symptoms,
        int price,
        String status,
        String paymentMethodLabel,
        String paymentStatus,
        Instant createdAt
    ) {}

    public record CreateMedicationRequest(
        @NotBlank @Size(min = 2, max = 140) String medicationName,
        @NotBlank @Size(min = 1, max = 80) String dosage,
        @NotBlank String timeOfDay, // MORNING, AFTERNOON, EVENING
        @NotBlank String scheduledTime
    ) {}

    public record MedicationReminderDto(
        Long id,
        String medicationName,
        String dosage,
        String timeOfDay,
        String scheduledTime,
        boolean takenToday
    ) {}

    public record CreateDoctorReviewRequest(
        @Min(1) @Max(5) int rating,
        @NotBlank @Size(min = 5, max = 1000) String comment
    ) {}

    public record DoctorReviewDto(
        Long id,
        Long doctorId,
        String patientName,
        int rating,
        String comment,
        Instant createdAt
    ) {}

    public record PharmacyOfferDto(
        String id,
        String medicineName,
        String activeIngredient,
        String category,
        String pharmacyName,
        String city,
        String address,
        int price,
        boolean inStock,
        boolean allergyDanger,
        String allergyWarning,
        String safeAlternative
    ) {}

    public record HealthPassportDto(
        String osmsStatus,
        String attachedClinic,
        String donorStatus,
        String dispensaryStatus,
        List<VaccinationRecord> vaccinations,
        List<SickLeaveRecord> sickLeaves
    ) {}

    public record VaccinationRecord(
        String vaccineName,
        String disease,
        String date,
        String batchNumber,
        String clinic
    ) {}

    public record SickLeaveRecord(
        String number,
        String period,
        String diagnosis,
        String doctorName,
        String status,
        String verificationCode
    ) {}
}
