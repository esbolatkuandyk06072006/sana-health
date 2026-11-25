package com.sana.health.repository;

import com.sana.health.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    Optional<Prescription> findByVerificationCodeIgnoreCase(String verificationCode);
    List<Prescription> findByPatientIdOrderByIssuedAtDesc(Long patientId);
    List<Prescription> findByDoctorIdOrderByIssuedAtDesc(Long doctorId);
    List<Prescription> findAllByOrderByIssuedAtDesc();
}
