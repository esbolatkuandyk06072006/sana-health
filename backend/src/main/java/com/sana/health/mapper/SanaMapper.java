package com.sana.health.mapper;

import com.sana.health.dto.AuthDtos.UserDto;
import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.entity.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SanaMapper {

    private final String publicUrl;

    public SanaMapper(@Value("${app.public-url:http://localhost:8080}") String publicUrl) {
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    public UserDto toUserDto(User user, Long doctorProfileId) {
        return new UserDto(
            user.getId(),
            user.getIin(),
            user.getEmail(),
            user.getFullName(),
            user.getPhone(),
            user.getBirthDate(),
            user.getGender(),
            user.getRole(),
            user.getAvatarUrl(),
            user.getPreferredLanguage(),
            doctorProfileId,
            user.isTwoFactorEnabled(),
            user.getCreatedAt()
        );
    }

    public DoctorDto toDoctorDto(DoctorProfile doc, String nextDate, String nextTime) {
        return new DoctorDto(
            doc.getId(),
            doc.getUser().getId(),
            doc.getUser().getFullName(),
            doc.getUser().getEmail(),
            doc.getUser().getAvatarUrl(),
            doc.getSpecialty(),
            doc.getSpecialtyRu(),
            doc.getSpecialtyKk(),
            doc.getDepartment(),
            doc.getRoomNumber(),
            doc.getExperienceYears(),
            doc.getRating(),
            doc.getReviewCount(),
            doc.getConsultationFee(),
            doc.getBio(),
            doc.getBioRu(),
            doc.getBioKk(),
            doc.getWorkStartHour(),
            doc.getWorkEndHour(),
            doc.getSlotDurationMinutes(),
            doc.getLanguages(),
            doc.isAvailable(),
            nextDate,
            nextTime,
            doc.getCity(),
            doc.getClinic() != null ? doc.getClinic().getId() : null,
            doc.getClinic() != null ? doc.getClinic().getName() : "Клиника Sana",
            doc.getClinic() != null ? doc.getClinic().getType().name() : "PAID"
        );
    }

    public AppointmentDto toAppointmentDto(Appointment a) {
        return new AppointmentDto(
            a.getId(),
            a.getPatient().getId(),
            a.getPatient().getFullName(),
            a.getPatient().getEmail(),
            a.getDoctor().getId(),
            a.getDoctor().getUser().getId(),
            a.getDoctor().getUser().getFullName(),
            a.getDoctor().getSpecialty(),
            a.getDoctor().getSpecialtyRu(),
            a.getDoctor().getSpecialtyKk(),
            a.getDoctor().getUser().getAvatarUrl(),
            a.getDoctor().getRoomNumber(),
            a.getAppointmentDate(),
            a.getStartTime(),
            a.getEndTime(),
            a.getStatus(),
            a.getQueueTicket(),
            a.getQueueNumber(),
            a.getReason(),
            a.getDoctorNotes(),
            a.getVersion(),
            a.getCreatedAt(),
            a.getPaidAmount(),
            a.getPaymentStatus(),
            a.getVisitVerificationStatus(),
            a.getDisputeReason()
        );
    }

    public AllergyDto toAllergyDto(Allergy allergy) {
        return new AllergyDto(
            allergy.getId(),
            allergy.getSubstance(),
            allergy.getActiveIngredient(),
            allergy.getSeverity(),
            allergy.getReaction(),
            allergy.getDiagnosedAt()
        );
    }

    public LabResultDto toLabResultDto(LabResult lab) {
        return new LabResultDto(
            lab.getId(),
            lab.getTestName(),
            lab.getResultValue(),
            lab.getUnit(),
            lab.getReferenceRange(),
            lab.getStatus(),
            lab.getPerformedAt(),
            lab.getDoctorName(),
            lab.getCategory(),
            lab.getVerificationCode()
        );
    }

    public MedicalRecordDto toMedicalRecordDto(MedicalRecord record, List<LabResult> labResults) {
        List<AllergyDto> allergyDtos = record.getAllergies().stream()
            .map(this::toAllergyDto)
            .toList();
        List<LabResultDto> labDtos = labResults.stream()
            .map(this::toLabResultDto)
            .toList();
        return new MedicalRecordDto(
            record.getId(),
            record.getPatient().getId(),
            record.getPatient().getFullName(),
            record.getPatient().getEmail(),
            record.getBloodType(),
            record.getHeightCm(),
            record.getWeightKg(),
            record.getChronicConditions(),
            record.getEmergencyContact(),
            record.getClinicalNotes(),
            allergyDtos,
            labDtos,
            record.getUpdatedAt()
        );
    }

    public PrescriptionDto toPrescriptionDto(Prescription p) {
        return new PrescriptionDto(
            p.getId(),
            p.getVerificationCode(),
            p.getDocumentType(),
            p.getPatient().getId(),
            p.getPatient().getFullName(),
            p.getDoctor().getId(),
            p.getDoctor().getUser().getFullName(),
            p.getDoctor().getSpecialtyRu(),
            p.getDoctor().getRoomNumber(),
            p.getMedicationName(),
            p.getActiveIngredient(),
            p.getDosage(),
            p.getFrequency(),
            p.getDurationDays(),
            p.getInstructions(),
            p.getDiagnosis(),
            p.getValidUntil(),
            p.getStatus(),
            p.getIssuedAt(),
            publicUrl + "/verify/" + p.getVerificationCode(),
            "/api/v1/prescriptions/" + p.getId() + "/pdf"
        );
    }

    public VerifyDocumentDto toVerifyDocumentDto(Prescription p) {
        return new VerifyDocumentDto(
            "ACTIVE".equalsIgnoreCase(p.getStatus()) || "DISPENSED".equalsIgnoreCase(p.getStatus()),
            p.getVerificationCode(),
            p.getDocumentType(),
            p.getStatus(),
            "Sana Smart Clinic",
            maskFullName(p.getPatient().getFullName()),
            p.getDoctor().getUser().getFullName(),
            p.getDoctor().getSpecialtyRu(),
            p.getMedicationName(),
            p.getActiveIngredient(),
            p.getDosage(),
            p.getFrequency(),
            p.getDurationDays(),
            p.getDiagnosis(),
            p.getValidUntil(),
            p.getIssuedAt()
        );
    }

    public NotificationDto toNotificationDto(NotificationEvent n) {
        return new NotificationDto(
            n.getId(),
            n.getTitle(),
            n.getMessage(),
            n.getType(),
            n.isReadFlag(),
            n.getCreatedAt()
        );
    }

    private String maskFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Patient";
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(" ");
            String part = parts[i];
            if (part.length() <= 2) {
                sb.append(part.charAt(0)).append("*");
            } else {
                sb.append(part.substring(0, 2)).append("***").append(part.charAt(part.length() - 1));
            }
        }
        return sb.toString();
    }
}
