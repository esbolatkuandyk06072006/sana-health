package com.sana.health.repository;

import com.sana.health.entity.PaymentCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentCardRepository extends JpaRepository<PaymentCard, Long> {
    List<PaymentCard> findByUserIdOrderByIsDefaultDescCreatedAtDesc(Long userId);
}
