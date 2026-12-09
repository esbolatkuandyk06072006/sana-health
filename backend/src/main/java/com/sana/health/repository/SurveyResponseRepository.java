package com.sana.health.repository;

import com.sana.health.entity.SurveyResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SurveyResponseRepository extends JpaRepository<SurveyResponse, Long> {
    List<SurveyResponse> findByUserIdOrderByCreatedAtDesc(Long userId);
}
