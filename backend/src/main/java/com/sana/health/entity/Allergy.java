package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "allergies")
public class Allergy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medical_record_id", nullable = false)
    private MedicalRecord medicalRecord;

    @Column(nullable = false, length = 140)
    private String substance;

    @Column(nullable = false, length = 140)
    private String activeIngredient;

    @Column(nullable = false, length = 30)
    private String severity; // HIGH, MODERATE, LOW

    @Column(length = 300)
    private String reaction;

    private LocalDate diagnosedAt;

    public Allergy() {}

    public Allergy(MedicalRecord medicalRecord, String substance, String activeIngredient, String severity, String reaction, LocalDate diagnosedAt) {
        this.medicalRecord = medicalRecord;
        this.substance = substance;
        this.activeIngredient = activeIngredient;
        this.severity = severity;
        this.reaction = reaction;
        this.diagnosedAt = diagnosedAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MedicalRecord getMedicalRecord() { return medicalRecord; }
    public void setMedicalRecord(MedicalRecord medicalRecord) { this.medicalRecord = medicalRecord; }

    public String getSubstance() { return substance; }
    public void setSubstance(String substance) { this.substance = substance; }

    public String getActiveIngredient() { return activeIngredient; }
    public void setActiveIngredient(String activeIngredient) { this.activeIngredient = activeIngredient; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getReaction() { return reaction; }
    public void setReaction(String reaction) { this.reaction = reaction; }

    public LocalDate getDiagnosedAt() { return diagnosedAt; }
    public void setDiagnosedAt(LocalDate diagnosedAt) { this.diagnosedAt = diagnosedAt; }
}
