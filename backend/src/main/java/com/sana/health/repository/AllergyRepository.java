package com.sana.health.repository;

import com.sana.health.entity.Allergy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllergyRepository extends JpaRepository<Allergy, Long> {
    List<Allergy> findByMedicalRecordPatientId(Long patientId);
}
