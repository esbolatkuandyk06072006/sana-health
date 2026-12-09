package com.sana.health.dto;

import com.sana.health.entity.AppointmentStatus;
import com.sana.health.entity.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ClinicalDtos {

    private ClinicalDtos() {}

    public record DoctorDto(
        Long id,
        Long userId,
        String fullName,
        String email,
        String avatarUrl,
        String specialty,
        String specialtyRu,
        String specialtyKk,
        String department,
        String roomNumber,
        int experienceYears,
        double rating,
        int reviewCount,
        int consultationFee,
        String bio,
        String bioRu,
        String bioKk,
        int workStartHour,
        int workEndHour,
        int slotDurationMinutes,
        String languages,
        boolean available,
        String nextAvailableDate,
        String nextAvailableTime,
        String city,
        Long clinicId,
        String clinicName,
        String clinicType
    ) {}

    public record TimeSlotDto(
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        boolean available
    ) {}

    public record CreateAppointmentRequest(
        @NotNull Long doctorId,
        @NotNull LocalDate appointmentDate,
        @NotNull LocalTime startTime,
        String reason,
        Boolean payWithWallet,
        Long cardId
    ) {
        public CreateAppointmentRequest(Long doctorId, LocalDate appointmentDate, LocalTime startTime, String reason) {
            this(doctorId, appointmentDate, startTime, reason, false, null);
        }

        public CreateAppointmentRequest(Long doctorId, LocalDate appointmentDate, LocalTime startTime, String reason, Boolean payWithWallet) {
            this(doctorId, appointmentDate, startTime, reason, payWithWallet, null);
        }
    }

    public record UpdateAppointmentStatusRequest(
        @NotNull AppointmentStatus status,
        String doctorNotes
    ) {}

    public record AppointmentDto(
        Long id,
        Long patientId,
        String patientName,
        String patientEmail,
        Long doctorId,
        Long doctorUserId,
        String doctorName,
        String doctorSpecialty,
        String doctorSpecialtyRu,
        String doctorSpecialtyKk,
        String doctorAvatarUrl,
        String roomNumber,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        AppointmentStatus status,
        String queueTicket,
        Integer queueNumber,
        String reason,
        String doctorNotes,
        Long version,
        Instant createdAt,
        int paidAmount,
        String paymentStatus,
        String visitVerificationStatus,
        String disputeReason
    ) {}

    public record AllergyDto(
        Long id,
        String substance,
        String activeIngredient,
        String severity,
        String reaction,
        LocalDate diagnosedAt
    ) {}

    public record CreateAllergyRequest(
        @NotBlank String substance,
        @NotBlank String activeIngredient,
        @NotBlank String severity,
        String reaction
    ) {}

    public record LabResultDto(
        Long id,
        String testName,
        String resultValue,
        String unit,
        String referenceRange,
        String status,
        LocalDate performedAt,
        String doctorName,
        String category,
        String verificationCode
    ) {}

    public record CreateLabResultRequest(
        @NotBlank String testName,
        @NotBlank String resultValue,
        String unit,
        String referenceRange,
        @NotBlank String status
    ) {}

    public record UpdateMedicalRecordRequest(
        String bloodType,
        Integer heightCm,
        Double weightKg,
        String chronicConditions,
        String emergencyContact,
        String clinicalNotes
    ) {}

    public record MedicalRecordDto(
        Long id,
        Long patientId,
        String patientName,
        String patientEmail,
        String bloodType,
        Integer heightCm,
        Double weightKg,
        String chronicConditions,
        String emergencyContact,
        String clinicalNotes,
        List<AllergyDto> allergies,
        List<LabResultDto> labResults,
        Instant updatedAt
    ) {}

    public record CreatePrescriptionRequest(
        @NotNull Long patientId,
        Long appointmentId,
        DocumentType documentType,
        @NotBlank String medicationName,
        @NotBlank String activeIngredient,
        String dosage,
        String frequency,
        Integer durationDays,
        String instructions,
        String diagnosis
    ) {}

    public record PrescriptionDto(
        Long id,
        String verificationCode,
        DocumentType documentType,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        String doctorSpecialtyRu,
        String roomNumber,
        String medicationName,
        String activeIngredient,
        String dosage,
        String frequency,
        Integer durationDays,
        String instructions,
        String diagnosis,
        LocalDate validUntil,
        String status,
        Instant issuedAt,
        String verifyUrl,
        String pdfDownloadUrl
    ) {}

    public record VerifyDocumentDto(
        boolean valid,
        String verificationCode,
        DocumentType documentType,
        String status,
        String clinicName,
        String patientNameMasked,
        String doctorName,
        String doctorSpecialty,
        String medicationName,
        String activeIngredient,
        String dosage,
        String frequency,
        Integer durationDays,
        String diagnosis,
        LocalDate validUntil,
        Instant issuedAt
    ) {}

    public record QueueEventDto(
        String eventType,
        Long appointmentId,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        String roomNumber,
        String queueTicket,
        Integer queueNumber,
        AppointmentStatus status,
        String message,
        Instant timestamp
    ) {}

    public record NotificationDto(
        Long id,
        String title,
        String message,
        String type,
        boolean readFlag,
        Instant createdAt
    ) {}

    public record AdminStatsDto(
        long totalPatients,
        long totalDoctors,
        long totalAppointments,
        long activeQueueCount,
        long totalPrescriptions,
        long completedVisits,
        List<AppointmentDto> recentAppointments,
        List<PrescriptionDto> recentPrescriptions
    ) {}
}
