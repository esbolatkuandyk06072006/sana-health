package com.sana.health.repository;

import com.sana.health.entity.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Long> {
    Optional<DoctorProfile> findByUserId(Long userId);
    List<DoctorProfile> findByAvailableTrueOrderByRatingDesc();

    @Query("""
        SELECT d FROM DoctorProfile d
        WHERE d.available = true AND (
            LOWER(d.user.fullName) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(d.specialty) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(d.specialtyRu) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(d.specialtyKk) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(d.department) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(d.bioRu) LIKE LOWER(CONCAT('%', :q, '%'))
        )
        ORDER BY d.rating DESC
    """)
    List<DoctorProfile> searchDoctors(@Param("q") String query);

    List<DoctorProfile> findBySpecialtyIgnoreCaseOrderByRatingDesc(String specialty);
}
