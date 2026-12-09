package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Doctor / Nurse Home Visit Request (DamuMed + Invivo mobile nurse combined with Sana Escrow payment).
 */
@Entity
@Table(name = "home_visits", indexes = {
    @Index(name = "idx_home_visit_patient", columnList = "patient_id")
})
public class HomeVisitRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private User patient;

    @Column(nullable = false, length = 40)
    private String serviceType; // THERAPIST, PEDIATRICIAN, NURSE_LAB, NURSE_IV

    @Column(nullable = false, length = 140)
    private String serviceTitle;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 260)
    private String address;

    @Column(length = 500)
    private String symptoms;

    @Column(nullable = false)
    private int price;

    @Column(nullable = false, length = 24)
    private String status = "DISPATCHED"; // DISPATCHED, ON_THE_WAY, COMPLETED, CANCELLED

    @Column(nullable = false, length = 64)
    private String paymentMethodLabel; // e.g. "KASPI •••• 4242" or "Кошелёк Sana"

    @Column(nullable = false, length = 24)
    private String paymentStatus = "HELD"; // HELD, CONFIRMED, REFUNDED

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public HomeVisitRequest() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getPatient() { return patient; }
    public void setPatient(User patient) { this.patient = patient; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public String getServiceTitle() { return serviceTitle; }
    public void setServiceTitle(String serviceTitle) { this.serviceTitle = serviceTitle; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentMethodLabel() { return paymentMethodLabel; }
    public void setPaymentMethodLabel(String paymentMethodLabel) { this.paymentMethodLabel = paymentMethodLabel; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
