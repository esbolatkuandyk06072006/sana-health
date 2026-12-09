package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Health Diary measurement (inspired by DamuMed + Apple Health):
 * BP (systolic/diastolic), PULSE, TEMP, GLUCOSE, WEIGHT.
 */
@Entity
@Table(name = "health_metrics", indexes = {
    @Index(name = "idx_metric_user_type", columnList = "user_id, metric_type")
})
public class HealthMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "metric_type", nullable = false, length = 24)
    private String metricType; // BP, PULSE, TEMP, GLUCOSE, WEIGHT

    @Column(nullable = false)
    private double valuePrimary; // systolic / bpm / C / mmol / kg

    private Double valueSecondary; // diastolic for BP

    @Column(nullable = false, length = 24)
    private String unit;

    @Column(length = 240)
    private String note;

    @Column(nullable = false)
    private Instant recordedAt = Instant.now();

    public HealthMetric() {}

    public HealthMetric(User user, String metricType, double valuePrimary, Double valueSecondary, String unit, String note, Instant recordedAt) {
        this.user = user;
        this.metricType = metricType;
        this.valuePrimary = valuePrimary;
        this.valueSecondary = valueSecondary;
        this.unit = unit;
        this.note = note;
        this.recordedAt = recordedAt != null ? recordedAt : Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getMetricType() { return metricType; }
    public void setMetricType(String metricType) { this.metricType = metricType; }

    public double getValuePrimary() { return valuePrimary; }
    public void setValuePrimary(double valuePrimary) { this.valuePrimary = valuePrimary; }

    public Double getValueSecondary() { return valueSecondary; }
    public void setValueSecondary(Double valueSecondary) { this.valueSecondary = valueSecondary; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}
