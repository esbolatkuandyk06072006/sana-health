package com.sana.health.repository;

import com.sana.health.entity.LabResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabResultRepository extends JpaRepository<LabResult, Long> {
    List<LabResult> findByMedicalRecordPatientIdOrderByPerformedAtDesc(Long patientId);
    List<LabResult> findByMedicalRecordIdOrderByPerformedAtDesc(Long medicalRecordId);
}
