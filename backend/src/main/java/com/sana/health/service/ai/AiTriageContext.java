package com.sana.health.service.ai;

import com.sana.health.entity.UrgencyLevel;

import java.util.List;

public record AiTriageContext(
    String userMessage,
    String language,
    String patientName,
    String bloodType,
    String chronicConditions,
    List<String> allergies
) {}
