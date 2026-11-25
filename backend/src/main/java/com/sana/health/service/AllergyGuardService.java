package com.sana.health.service;

import com.sana.health.entity.Allergy;
import com.sana.health.exception.AllergyConflictException;
import com.sana.health.repository.AllergyRepository;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Clinical Allergy Guard: cross-checks prescribed medications and active ingredients
 * against the patient's EMR allergy registry, including pharmacological drug classes
 * and common brand names in RU/EN/KK.
 */
@Service
public class AllergyGuardService {

    private record DrugClassRule(String className, List<String> keywords, List<String> safeAlternatives) {}

    private static final List<DrugClassRule> DRUG_CLASSES = List.of(
        new DrugClassRule(
            "Пенициллины / Бета-лактамы (Penicillins)",
            List.of("пенициллин", "penicillin", "амоксициллин", "amoxicillin", "аугментин", "augmentin",
                    "флемоксин", "flemoxin", "ампициллин", "ampicillin", "амоксиклав", "amoxiclav",
                    "пиперациллин", "piperacillin", "бета-лактам", "beta-lactam"),
            List.of("Азитромицин (макролид)", "Кларитромицин", "Доксициклин (по показаниям)")
        ),
        new DrugClassRule(
            "НПВС / Салицилаты (NSAIDs / Salicylates)",
            List.of("аспирин", "aspirin", "ацетилсалицил", "acetylsalicylic", "ибупрофен", "ibuprofen",
                    "нурофен", "nurofen", "кеторолак", "ketorolac", "диклофенак", "diclofenac",
                    "нимесулид", "nimesulide", "нпвс", "nsaid"),
            List.of("Парацетамол (Ацетаминофен)", "Немедикаментозная терапия")
        ),
        new DrugClassRule(
            "Цефалоспорины (Cephalosporins)",
            List.of("цефтриаксон", "ceftriaxone", "цефазолин", "cefazolin", "цефуроксим", "cefuroxime",
                    "цефиксим", "cefixime", "цефалоспорин", "cephalosporin"),
            List.of("Азитромицин", "Левофлоксацин (по назначению врача)")
        ),
        new DrugClassRule(
            "Сульфаниламиды (Sulfonamides)",
            List.of("сульфаметоксазол", "sulfamethoxazole", "бисептол", "biseptol", "ко-тримоксазол",
                    "sulfonamide", "сульфаниламид"),
            List.of("Нитрофурантоин", "Фосфомицин")
        ),
        new DrugClassRule(
            "Местные анестетики амидного ряда (Lidocaine)",
            List.of("лидокаин", "lidocaine", "новокаин", "novocaine", "прокаин", "procaine", "ультракаин"),
            List.of("Артикаин (после аллергопробы)", "Мепивакаин")
        )
    );

    private final AllergyRepository allergyRepository;

    public AllergyGuardService(AllergyRepository allergyRepository) {
        this.allergyRepository = allergyRepository;
    }

    public void validateSafePrescription(Long patientId, String medicationName, String activeIngredient) {
        List<Allergy> allergies = allergyRepository.findByMedicalRecordPatientId(patientId);
        if (allergies.isEmpty()) {
            return;
        }

        String medLower = normalize(medicationName);
        String ingLower = normalize(activeIngredient);

        for (Allergy allergy : allergies) {
            String subLower = normalize(allergy.getSubstance());
            String allergyIngLower = normalize(allergy.getActiveIngredient());

            // 1. Direct text/substring match
            if (isDirectMatch(medLower, ingLower, subLower, allergyIngLower)) {
                throw buildConflict(medicationName, activeIngredient, allergy, "Прямое совпадение действующего вещества",
                    List.of("Подберите препарат из другой фармакологической группы"));
            }

            // 2. Cross-reactivity via pharmacological drug class
            for (DrugClassRule rule : DRUG_CLASSES) {
                boolean allergyInClass = matchesRule(subLower, rule) || matchesRule(allergyIngLower, rule);
                boolean drugInClass = matchesRule(medLower, rule) || matchesRule(ingLower, rule);
                if (allergyInClass && drugInClass) {
                    throw buildConflict(medicationName, activeIngredient, allergy,
                        "Перекрёстная аллергия в классе: " + rule.className(),
                        rule.safeAlternatives());
                }
            }
        }
    }

    private boolean isDirectMatch(String med, String ing, String sub, String allergyIng) {
        return (!sub.isEmpty() && (med.contains(sub) || ing.contains(sub) || sub.contains(ing)))
            || (!allergyIng.isEmpty() && (med.contains(allergyIng) || ing.contains(allergyIng) || allergyIng.contains(ing)));
    }

    private boolean matchesRule(String value, DrugClassRule rule) {
        if (value == null || value.isEmpty()) return false;
        for (String kw : rule.keywords()) {
            if (value.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private AllergyConflictException buildConflict(
        String medicationName,
        String activeIngredient,
        Allergy allergy,
        String reason,
        List<String> safeAlternatives
    ) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("blockedMedication", medicationName);
        details.put("activeIngredient", activeIngredient);
        details.put("patientAllergy", allergy.getSubstance());
        details.put("allergyActiveIngredient", allergy.getActiveIngredient());
        details.put("severity", allergy.getSeverity());
        details.put("expectedReaction", allergy.getReaction());
        details.put("conflictReason", reason);
        details.put("safeAlternatives", safeAlternatives);

        String message = String.format(
            "ALLERGY GUARD: Выписка препарата «%s» (%s) ЗАБЛОКИРОВАНА! У пациента зафиксирована аллергия на «%s» (риск: %s — %s). %s.",
            medicationName,
            activeIngredient,
            allergy.getSubstance(),
            allergy.getSeverity(),
            allergy.getReaction() != null ? allergy.getReaction() : "тяжёлая аллергическая реакция",
            reason
        );
        return new AllergyConflictException(message, details);
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }
}
