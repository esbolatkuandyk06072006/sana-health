package com.sana.health.repository;

import com.sana.health.entity.MessengerMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessengerMessageRepository extends JpaRepository<MessengerMessage, Long> {
    List<MessengerMessage> findByPatientIdOrderByCreatedAtAsc(Long patientId);
}
