package com.sana.health.service.ai;

import com.sana.health.entity.UrgencyLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SanaAiTriageTest {

    private final ClinicalTriageStrategy strategy = new ClinicalTriageStrategy();

    @Test
    @DisplayName("Sana AI recommends ENT for sore throat symptoms and incorporates EMR allergies")
    void shouldRecommendEntAndIncludeAllergyWarning() {
        AiTriageContext ctx = new AiTriageContext(
            "Сильно болит горло при глотании и температура 38.1",
            "ru",
            "Данияр Серикбаев",
            "A(II) Rh+",
            "Сезонный ринит",
            List.of("Пенициллин (Penicillin)")
        );

        AiTriageResult result = strategy.analyze(ctx);

        assertThat(result.recommendedSpecialty()).isEqualTo("ENT");
        assertThat(result.urgencyLevel()).isEqualTo(UrgencyLevel.MEDIUM);
        assertThat(result.strategyName()).isEqualTo("ClinicalTriageStrategy");
        assertThat(result.replyText()).contains("Пенициллин").contains("Дисклеймер");
    }

    @Test
    @DisplayName("Sana AI escalates chest pain red-flag symptoms to URGENT Cardiologist")
    void shouldDetectUrgentRedFlags() {
        AiTriageContext ctx = new AiTriageContext(
            "Давит грудь, боль в груди и не хватает воздуха",
            "ru",
            "Данияр",
            "O(I) Rh+",
            null,
            List.of()
        );

        AiTriageResult result = strategy.analyze(ctx);

        assertThat(result.recommendedSpecialty()).isEqualTo("Cardiologist");
        assertThat(result.urgencyLevel()).isEqualTo(UrgencyLevel.URGENT);
    }

    @Test
    @DisplayName("Sana AI responds in Kazakh when Kazakh symptoms are provided")
    void shouldRespondInKazakh() {
        AiTriageContext ctx = new AiTriageContext(
            "Тамағым қатты ауырып тұр және қызуым бар",
            "kk",
            "Данияр",
            "A(II) Rh+",
            null,
            List.of("Пенициллин")
        );

        AiTriageResult result = strategy.analyze(ctx);

        assertThat(result.recommendedSpecialty()).isEqualTo("ENT");
        assertThat(result.replyText()).contains("Ескерту");
    }
}
