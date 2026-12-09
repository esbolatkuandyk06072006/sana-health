package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Pillbox / Medication Schedule Tracker (daily morning/afternoon/evening checklist).
 */
@Entity
@Table(name = "medication_reminders", indexes = {
    @Index(name = "idx_medrem_user", columnList = "user_id")
})
public class MedicationReminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 140)
    private String medicationName;

    @Column(nullable = false, length = 80)
    private String dosage;

    @Column(nullable = false, length = 24)
    private String timeOfDay; // MORNING, AFTERNOON, EVENING

    @Column(nullable = false, length = 16)
    private String scheduledTime; // "08:30", "14:00", "21:00"

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean takenToday = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public MedicationReminder() {}

    public MedicationReminder(User user, String medicationName, String dosage, String timeOfDay, String scheduledTime, boolean takenToday) {
        this.user = user;
        this.medicationName = medicationName;
        this.dosage = dosage;
        this.timeOfDay = timeOfDay;
        this.scheduledTime = scheduledTime;
        this.takenToday = takenToday;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getMedicationName() { return medicationName; }
    public void setMedicationName(String medicationName) { this.medicationName = medicationName; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public String getTimeOfDay() { return timeOfDay; }
    public void setTimeOfDay(String timeOfDay) { this.timeOfDay = timeOfDay; }

    public String getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(String scheduledTime) { this.scheduledTime = scheduledTime; }

    public boolean isTakenToday() { return takenToday; }
    public void setTakenToday(boolean takenToday) { this.takenToday = takenToday; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
