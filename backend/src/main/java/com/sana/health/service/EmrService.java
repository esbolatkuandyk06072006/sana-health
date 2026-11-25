package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.entity.*;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class EmrService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final AllergyRepository allergyRepository;
    private final LabResultRepository labResultRepository;
    private final UserRepository userRepository;
    private final SanaMapper mapper;

    public EmrService(
        MedicalRecordRepository medicalRecordRepository,
        AllergyRepository allergyRepository,
        LabResultRepository labResultRepository,
        UserRepository userRepository,
        SanaMapper mapper
    ) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.allergyRepository = allergyRepository;
        this.labResultRepository = labResultRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Transactional
    public MedicalRecordDto getOrCreateRecord(Long patientId) {
        MedicalRecord record = findOrCreateEntity(patientId);
        List<LabResult> labs = labResultRepository.findByMedicalRecordPatientIdOrderByPerformedAtDesc(patientId);
        return mapper.toMedicalRecordDto(record, labs);
    }

    @Transactional
    public MedicalRecordDto updateRecord(Long patientId, UpdateMedicalRecordRequest req) {
        MedicalRecord record = findOrCreateEntity(patientId);
        if (req.bloodType() != null) record.setBloodType(req.bloodType());
        if (req.heightCm() != null) record.setHeightCm(req.heightCm());
        if (req.weightKg() != null) record.setWeightKg(req.weightKg());
        if (req.chronicConditions() != null) record.setChronicConditions(req.chronicConditions());
        if (req.emergencyContact() != null) record.setEmergencyContact(req.emergencyContact());
        if (req.clinicalNotes() != null) record.setClinicalNotes(req.clinicalNotes());
        record.setUpdatedAt(Instant.now());
        medicalRecordRepository.save(record);
        List<LabResult> labs = labResultRepository.findByMedicalRecordPatientIdOrderByPerformedAtDesc(patientId);
        return mapper.toMedicalRecordDto(record, labs);
    }

    @Transactional
    public AllergyDto addAllergy(Long patientId, CreateAllergyRequest req) {
        MedicalRecord record = findOrCreateEntity(patientId);
        Allergy allergy = new Allergy(
            record,
            req.substance().trim(),
            req.activeIngredient().trim(),
            req.severity().toUpperCase(),
            req.reaction(),
            LocalDate.now()
        );
        Allergy saved = allergyRepository.save(allergy);
        record.getAllergies().add(saved);
        record.setUpdatedAt(Instant.now());
        return mapper.toAllergyDto(saved);
    }

    @Transactional
    public void deleteAllergy(Long patientId, Long allergyId) {
        Allergy allergy = allergyRepository.findById(allergyId)
            .orElseThrow(() -> new ResourceNotFoundException("Запись об аллергии не найдена."));
        if (!allergy.getMedicalRecord().getPatient().getId().equals(patientId)) {
            throw new ResourceNotFoundException("Аллергия не принадлежит этому пациенту.");
        }
        allergy.getMedicalRecord().getAllergies().remove(allergy);
        allergyRepository.delete(allergy);
    }

    @Transactional
    public LabResultDto addLabResult(Long patientId, CreateLabResultRequest req, String doctorName) {
        MedicalRecord record = findOrCreateEntity(patientId);
        LabResult lab = new LabResult(
            record,
            req.testName().trim(),
            req.resultValue().trim(),
            req.unit(),
            req.referenceRange(),
            req.status().toUpperCase(),
            LocalDate.now(),
            doctorName
        );
        LabResult saved = labResultRepository.save(lab);
        record.setUpdatedAt(Instant.now());
        return mapper.toLabResultDto(saved);
    }

    public List<User> listPatients() {
        return userRepository.findByRole(Role.PATIENT);
    }

    private MedicalRecord findOrCreateEntity(Long patientId) {
        return medicalRecordRepository.findByPatientId(patientId)
            .orElseGet(() -> {
                User patient = userRepository.findById(patientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Пациент не найден."));
                MedicalRecord mr = new MedicalRecord();
                mr.setPatient(patient);
                return medicalRecordRepository.save(mr);
            });
    }
}
