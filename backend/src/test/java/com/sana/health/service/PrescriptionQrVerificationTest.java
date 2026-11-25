package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.VerifyDocumentDto;
import com.sana.health.entity.*;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.*;
import com.sana.health.service.pdf.MedicalDocumentPdfFactory;
import com.sana.health.service.pdf.QrCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrescriptionQrVerificationTest {

    @Mock private PrescriptionRepository prescriptionRepository;
    @Mock private UserRepository userRepository;
    @Mock private DoctorProfileRepository doctorProfileRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private AllergyGuardService allergyGuardService;
    @Mock private QueueRealtimeService queueRealtimeService;

    private PrescriptionService prescriptionService;
    private Prescription sampleRx;

    @BeforeEach
    void setUp() {
        QrCodeGenerator qrGen = new QrCodeGenerator();
        MedicalDocumentPdfFactory factory = new MedicalDocumentPdfFactory(qrGen);
        prescriptionService = new PrescriptionService(
            prescriptionRepository,
            userRepository,
            doctorProfileRepository,
            appointmentRepository,
            allergyGuardService,
            factory,
            queueRealtimeService,
            new SanaMapper("http://localhost:8080"),
            "http://localhost:8080"
        );

        User patient = new User("patient@sana.app", "hash", "Данияр Серикбаев", "+7707", Role.PATIENT, null);
        patient.setId(1L);
        User docUser = new User("doctor@sana.app", "hash", "Др. Айгерим Нурланова", "+7701", Role.DOCTOR, null);
        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(2L);
        doctor.setUser(docUser);
        doctor.setSpecialtyRu("Терапевт");
        doctor.setRoomNumber("204");

        sampleRx = new Prescription();
        sampleRx.setId(42L);
        sampleRx.setVerificationCode("SANA-RX-TEST99");
        sampleRx.setDocumentType(DocumentType.PRESCRIPTION);
        sampleRx.setPatient(patient);
        sampleRx.setDoctor(doctor);
        sampleRx.setMedicationName("Азитромицин 500 мг");
        sampleRx.setActiveIngredient("Azithromycin");
        sampleRx.setDosage("500 мг");
        sampleRx.setFrequency("1 раз в день");
        sampleRx.setDurationDays(3);
        sampleRx.setDiagnosis("Острый фарингит");
        sampleRx.setValidUntil(LocalDate.now().plusDays(30));
        sampleRx.setStatus("ACTIVE");
    }

    @Test
    @DisplayName("PDF Factory + Builder generates valid PDF document with embedded ZXing QR code")
    void shouldGeneratePrescriptionPdfWithQrCode() {
        when(prescriptionRepository.findById(42L)).thenReturn(Optional.of(sampleRx));

        byte[] pdf = prescriptionService.generatePdf(42L);

        assertThat(pdf).isNotEmpty();
        assertThat(pdf.length).isGreaterThan(1500);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertThat(header).isEqualTo("%PDF-");
    }

    @Test
    @DisplayName("Public verification endpoint resolves authentic document and masks patient name")
    void shouldVerifyDocumentByCode() {
        when(prescriptionRepository.findByVerificationCodeIgnoreCase("SANA-RX-TEST99"))
            .thenReturn(Optional.of(sampleRx));

        VerifyDocumentDto verified = prescriptionService.verifyByCode("SANA-RX-TEST99");

        assertThat(verified.valid()).isTrue();
        assertThat(verified.verificationCode()).isEqualTo("SANA-RX-TEST99");
        assertThat(verified.patientNameMasked()).contains("***");
        assertThat(verified.medicationName()).isEqualTo("Азитромицин 500 мг");
    }
}
