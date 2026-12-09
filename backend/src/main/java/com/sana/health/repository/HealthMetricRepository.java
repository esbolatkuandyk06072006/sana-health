package com.sana.health.repository;

import com.sana.health.entity.HealthMetric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HealthMetricRepository extends JpaRepository<HealthMetric, Long> {
    List<HealthMetric> findByUserIdOrderByRecordedAtDesc(Long userId);
    List<HealthMetric> findByUserIdAndMetricTypeOrderByRecordedAtAsc(Long userId, String metricType);
}
