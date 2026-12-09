package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "messenger_messages", indexes = {
    @Index(name = "idx_msg_patient", columnList = "patient_id")
})
public class MessengerMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private User patient;

    @Column(nullable = false, length = 140)
    private String senderName;

    @Column(nullable = false, length = 24)
    private String senderRole; // PATIENT, CLINIC, DOCTOR

    @Column(nullable = false, length = 1500)
    private String content;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public MessengerMessage() {}

    public MessengerMessage(User patient, String senderName, String senderRole, String content) {
        this.patient = patient;
        this.senderName = senderName;
        this.senderRole = senderRole;
        this.content = content;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getPatient() { return patient; }
    public void setPatient(User patient) { this.patient = patient; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getSenderRole() { return senderRole; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
