package com.sana.health.service;

import com.sana.health.entity.Allergy;
import com.sana.health.entity.MedicalRecord;
import com.sana.health.exception.AllergyConflictException;
import com.sana.health.repository.AllergyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AllergyGuardServiceTest {

    @Mock
    private AllergyRepository allergyRepository;

    private AllergyGuardService allergyGuardService;

    @BeforeEach
    void setUp() {
        allergyGuardService = new AllergyGuardService(allergyRepository);
        MedicalRecord mr = new MedicalRecord();
        Allergy penicillinAllergy = new Allergy(mr, "Пенициллин", "Penicillin", "HIGH", "Отёк Квинке", LocalDate.now());
        Allergy aspirinAllergy = new Allergy(mr, "Аспирин", "Acetylsalicylic acid", "MODERATE", "Крапивница", LocalDate.now());
        when(allergyRepository.findByMedicalRecordPatientId(1L))
            .thenReturn(List.of(penicillinAllergy, aspirinAllergy));
    }

    @Test
    @DisplayName("Allergy Guard blocks cross-reactive Amoxicillin for patient with Penicillin allergy")
    void shouldBlockAmoxicillinWhenPenicillinAllergyPresent() {
        assertThatThrownBy(() ->
            allergyGuardService.validateSafePrescription(1L, "Аугментин 875/125", "Amoxicillin + Clavulanic acid")
        )
            .isInstanceOf(AllergyConflictException.class)
            .hasMessageContaining("ALLERGY GUARD")
            .satisfies(ex -> {
                AllergyConflictException ace = (AllergyConflictException) ex;
                assertThat(ace.getConflictDetails()).containsKey("safeAlternatives");
                assertThat(ace.getConflictDetails().get("patientAllergy")).isEqualTo("Пенициллин");
            });
    }

    @Test
    @DisplayName("Allergy Guard blocks NSAID Ibuprofen for patient with Aspirin/Salicylate allergy")
    void shouldBlockIbuprofenWhenAspirinAllergyPresent() {
        assertThatThrownBy(() ->
            allergyGuardService.validateSafePrescription(1L, "Нурофен 400 мг", "Ibuprofen")
        )
            .isInstanceOf(AllergyConflictException.class)
            .hasMessageContaining("ЗАБЛОКИРОВАНА");
    }

    @Test
    @DisplayName("Allergy Guard allows safe macrolide Azithromycin for patient with Penicillin allergy")
    void shouldAllowSafeAlternativeMedication() {
        assertThatCode(() ->
            allergyGuardService.validateSafePrescription(1L, "Азитромицин 500 мг", "Azithromycin")
        ).doesNotThrowAnyException();
    }
}
