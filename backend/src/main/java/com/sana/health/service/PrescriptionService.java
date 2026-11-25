package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.entity.*;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.*;
import com.sana.health.service.pdf.MedicalDocumentPdfFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final AppointmentRepository appointmentRepository;
    private final AllergyGuardService allergyGuardService;
    private final MedicalDocumentPdfFactory pdfFactory;
    private final QueueRealtimeService queueRealtimeService;
    private final SanaMapper mapper;
    private final String publicUrl;

    public PrescriptionService(
        PrescriptionRepository prescriptionRepository,
        UserRepository userRepository,
        DoctorProfileRepository doctorProfileRepository,
        AppointmentRepository appointmentRepository,
        AllergyGuardService allergyGuardService,
        MedicalDocumentPdfFactory pdfFactory,
        QueueRealtimeService queueRealtimeService,
        SanaMapper mapper,
        @Value("${app.public-url:http://localhost:8080}") String publicUrl
    ) {
        this.prescriptionRepository = prescriptionRepository;
        this.userRepository = userRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.appointmentRepository = appointmentRepository;
        this.allergyGuardService = allergyGuardService;
        this.pdfFactory = pdfFactory;
        this.queueRealtimeService = queueRealtimeService;
        this.mapper = mapper;
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    @Transactional
    public PrescriptionDto createPrescription(Long doctorUserId, CreatePrescriptionRequest req) {
        User patient = userRepository.findById(req.patientId())
            .orElseThrow(() -> new ResourceNotFoundException("Пациент не найден."));
        DoctorProfile doctor = doctorProfileRepository.findByUserId(doctorUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Профиль врача не найден."));

        DocumentType docType = req.documentType() != null ? req.documentType() : DocumentType.PRESCRIPTION;

        // Run Allergy Guard for prescriptions
        if (docType == DocumentType.PRESCRIPTION) {
            allergyGuardService.validateSafePrescription(patient.getId(), req.medicationName(), req.activeIngredient());
        }

        Prescription rx = new Prescription();
        rx.setVerificationCode(generateVerificationCode(docType));
        rx.setDocumentType(docType);
        rx.setPatient(patient);
        rx.setDoctor(doctor);
        if (req.appointmentId() != null) {
            appointmentRepository.findById(req.appointmentId()).ifPresent(rx::setAppointment);
        }
        rx.setMedicationName(req.medicationName().trim());
        rx.setActiveIngredient(req.activeIngredient().trim());
        rx.setDosage(req.dosage() != null ? req.dosage().trim() : "По схеме");
        rx.setFrequency(req.frequency() != null ? req.frequency().trim() : "2 раза в день");
        rx.setDurationDays(req.durationDays() != null ? req.durationDays() : 7);
        rx.setInstructions(req.instructions());
        rx.setDiagnosis(req.diagnosis());
        rx.setValidUntil(LocalDate.now().plusDays(30));
        rx.setStatus("ACTIVE");

        Prescription saved = prescriptionRepository.save(rx);

        String title = docType == DocumentType.MEDICAL_CERTIFICATE ? "Выдана медицинская справка" : "Выписан электронный рецепт";
        String msg = doctor.getUser().getFullName() + " оформил(а): " + saved.getMedicationName() + " (код " + saved.getVerificationCode() + ")";
        queueRealtimeService.notifyUser(patient, title, msg, "PRESCRIPTION_ISSUED");

        return mapper.toPrescriptionDto(saved);
    }

    public List<PrescriptionDto> listForUser(Long userId, Role role) {
        List<Prescription> list;
        if (role == Role.DOCTOR) {
            DoctorProfile doc = doctorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Профиль врача не найден."));
            list = prescriptionRepository.findByDoctorIdOrderByIssuedAtDesc(doc.getId());
        } else if (role == Role.ADMIN) {
            list = prescriptionRepository.findAllByOrderByIssuedAtDesc();
        } else {
            list = prescriptionRepository.findByPatientIdOrderByIssuedAtDesc(userId);
        }
        return list.stream().map(mapper::toPrescriptionDto).toList();
    }

    public byte[] generatePdf(Long prescriptionId) {
        Prescription rx = prescriptionRepository.findById(prescriptionId)
            .orElseThrow(() -> new ResourceNotFoundException("Документ не найден."));
        String verifyUrl = publicUrl + "/verify/" + rx.getVerificationCode();
        return pdfFactory.getBuilder(rx.getDocumentType())
            .withPrescription(rx)
            .withVerificationUrl(verifyUrl)
            .build();
    }

    public VerifyDocumentDto verifyByCode(String verificationCode) {
        Prescription rx = prescriptionRepository.findByVerificationCodeIgnoreCase(verificationCode.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Документ с кодом «" + verificationCode + "» не найден в реестре Sana."));
        return mapper.toVerifyDocumentDto(rx);
    }

    private String generateVerificationCode(DocumentType type) {
        String prefix = type == DocumentType.MEDICAL_CERTIFICATE ? "SANA-CERT-" : "SANA-RX-";
        return prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
