package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "lab_orders", indexes = {
    @Index(name = "idx_lab_order_patient", columnList = "patient_id")
})
public class LabOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private User patient;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "clinic_id")
    private Clinic clinic;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "lab_test_id", nullable = false)
    private LabTestCatalog labTest;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false)
    private int price;

    @Column(nullable = false, length = 24)
    private String status = "ORDERED"; // ORDERED, COMPLETED, CANCELLED

    @Column(nullable = false, length = 24)
    private String paymentStatus = "HELD"; // HELD, CONFIRMED, REFUNDED

    @Column(nullable = false, unique = true, length = 64)
    private String verificationCode;

    @Column(nullable = false)
    private LocalDate scheduledDate;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public LabOrder() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getPatient() { return patient; }
    public void setPatient(User patient) { this.patient = patient; }

    public Clinic getClinic() { return clinic; }
    public void setClinic(Clinic clinic) { this.clinic = clinic; }

    public LabTestCatalog getLabTest() { return labTest; }
    public void setLabTest(LabTestCatalog labTest) { this.labTest = labTest; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getVerificationCode() { return verificationCode; }
    public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
