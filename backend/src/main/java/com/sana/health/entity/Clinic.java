package com.sana.health.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "clinics", indexes = {
    @Index(name = "idx_clinic_city", columnList = "city"),
    @Index(name = "idx_clinic_type", columnList = "type")
})
public class Clinic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 80)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ClinicType type = ClinicType.PAID;

    @Column(nullable = false, length = 240)
    private String address;

    @Column(nullable = false)
    private double rating = 4.8;

    @Column(nullable = false, length = 100)
    private String workingHours = "08:00 – 20:00";

    @Column(length = 40)
    private String phone;

    @Column(length = 800)
    private String description;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean labAvailable = true;

    public Clinic() {}

    public Clinic(String name, String city, ClinicType type, String address, double rating,
                  String workingHours, String phone, String description, boolean labAvailable) {
        this.name = name;
        this.city = city;
        this.type = type;
        this.address = address;
        this.rating = rating;
        this.workingHours = workingHours;
        this.phone = phone;
        this.description = description;
        this.labAvailable = labAvailable;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public ClinicType getType() { return type; }
    public void setType(ClinicType type) { this.type = type; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public String getWorkingHours() { return workingHours; }
    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isLabAvailable() { return labAvailable; }
    public void setLabAvailable(boolean labAvailable) { this.labAvailable = labAvailable; }
}
