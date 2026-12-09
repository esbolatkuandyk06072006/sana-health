package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "lab_results")
public class LabResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medical_record_id", nullable = false)
    private MedicalRecord medicalRecord;

    @Column(nullable = false, length = 160)
    private String testName;

    @Column(nullable = false, length = 60)
    private String resultValue;

    @Column(length = 40)
    private String unit;

    @Column(length = 80)
    private String referenceRange;

    @Column(nullable = false, length = 24)
    private String status; // NORMAL, ATTENTION, CRITICAL

    @Column(nullable = false)
    private LocalDate performedAt;

    @Column(length = 140)
    private String doctorName;

    @Column(length = 32)
    private String category = "BLOOD"; // BLOOD, URINE, STOOL, SALIVA, DIAGNOSTICS

    @Column(length = 64)
    private String verificationCode;

    public LabResult() {}

    public LabResult(MedicalRecord medicalRecord, String testName, String resultValue, String unit,
                     String referenceRange, String status, LocalDate performedAt, String doctorName) {
        this.medicalRecord = medicalRecord;
        this.testName = testName;
        this.resultValue = resultValue;
        this.unit = unit;
        this.referenceRange = referenceRange;
        this.status = status;
        this.performedAt = performedAt;
        this.doctorName = doctorName;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MedicalRecord getMedicalRecord() { return medicalRecord; }
    public void setMedicalRecord(MedicalRecord medicalRecord) { this.medicalRecord = medicalRecord; }

    public String getTestName() { return testName; }
    public void setTestName(String testName) { this.testName = testName; }

    public String getResultValue() { return resultValue; }
    public void setResultValue(String resultValue) { this.resultValue = resultValue; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getReferenceRange() { return referenceRange; }
    public void setReferenceRange(String referenceRange) { this.referenceRange = referenceRange; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getPerformedAt() { return performedAt; }
    public void setPerformedAt(LocalDate performedAt) { this.performedAt = performedAt; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public String getCategory() { return category != null ? category : "BLOOD"; }
    public void setCategory(String category) { this.category = category; }

    public String getVerificationCode() { return verificationCode; }
    public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }
}
