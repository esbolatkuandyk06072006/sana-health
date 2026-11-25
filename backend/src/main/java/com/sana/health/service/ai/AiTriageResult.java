package com.sana.health.service.ai;

import com.sana.health.entity.UrgencyLevel;

public record AiTriageResult(
    String replyText,
    UrgencyLevel urgencyLevel,
    String recommendedSpecialty,
    String strategyName
) {}
