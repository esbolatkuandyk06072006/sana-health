package com.sana.health.repository;

import com.sana.health.entity.DoctorReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DoctorReviewRepository extends JpaRepository<DoctorReview, Long> {
    List<DoctorReview> findByDoctorIdOrderByCreatedAtDesc(Long doctorId);
}
