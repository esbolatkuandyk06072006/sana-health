package com.sana.health.repository;

import com.sana.health.entity.Clinic;
import com.sana.health.entity.ClinicType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClinicRepository extends JpaRepository<Clinic, Long> {
    List<Clinic> findByCityIgnoreCaseOrderByRatingDesc(String city);
    List<Clinic> findByCityIgnoreCaseAndTypeOrderByRatingDesc(String city, ClinicType type);
    List<Clinic> findByTypeOrderByRatingDesc(ClinicType type);
    List<Clinic> findAllByOrderByRatingDesc();
}
