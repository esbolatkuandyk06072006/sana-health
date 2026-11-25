package com.sana.health.service.ai;

/**
 * Strategy pattern interface for Sana AI clinical symptom triage.
 */
public interface AiTriageStrategy {
    boolean isAvailable();
    int priority();
    AiTriageResult analyze(AiTriageContext context);
}
