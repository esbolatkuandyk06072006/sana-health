package com.sana.health.repository;

import com.sana.health.entity.MedicationReminder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicationReminderRepository extends JpaRepository<MedicationReminder, Long> {
    List<MedicationReminder> findByUserIdOrderByScheduledTimeAsc(Long userId);
}
