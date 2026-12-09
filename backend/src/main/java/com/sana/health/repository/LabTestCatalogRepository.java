package com.sana.health.repository;

import com.sana.health.entity.LabTestCatalog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabTestCatalogRepository extends JpaRepository<LabTestCatalog, Long> {
    List<LabTestCatalog> findByCategoryIgnoreCaseOrderByNameAsc(String category);
    List<LabTestCatalog> findAllByOrderByCategoryAscNameAsc();
    Optional<LabTestCatalog> findByCode(String code);
}
