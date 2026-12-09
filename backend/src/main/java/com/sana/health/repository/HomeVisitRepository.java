package com.sana.health.repository;

import com.sana.health.entity.HomeVisitRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HomeVisitRepository extends JpaRepository<HomeVisitRequest, Long> {
    List<HomeVisitRequest> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}
