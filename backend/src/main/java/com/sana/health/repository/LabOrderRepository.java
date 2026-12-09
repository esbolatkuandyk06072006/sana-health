package com.sana.health.repository;

import com.sana.health.entity.LabOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabOrderRepository extends JpaRepository<LabOrder, Long> {
    List<LabOrder> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    Optional<LabOrder> findByVerificationCode(String verificationCode);
}
