package com.sana.health.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "doctor_profiles")
public class DoctorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, length = 100)
    private String specialty;

    @Column(nullable = false, length = 120)
    private String specialtyRu;

    @Column(nullable = false, length = 120)
    private String specialtyKk;

    @Column(nullable = false, length = 120)
    private String department;

    @Column(nullable = false, length = 30)
    private String roomNumber;

    @Column(nullable = false)
    private int experienceYears;

    @Column(nullable = false)
    private double rating;

    @Column(nullable = false)
    private int reviewCount;

    @Column(nullable = false)
    private int consultationFee;

    @Column(length = 800)
    private String bio;

    @Column(length = 800)
    private String bioRu;

    @Column(length = 800)
    private String bioKk;

    @Column(nullable = false)
    private int workStartHour = 9;

    @Column(nullable = false)
    private int workEndHour = 18;

    @Column(nullable = false)
    private int slotDurationMinutes = 30;

    @Column(length = 120)
    private String languages = "RU, ҚАЗ, EN";

    @Column(nullable = false)
    private boolean available = true;

    @Column(length = 80)
    private String city = "Алматы";

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "clinic_id")
    private Clinic clinic;

    public DoctorProfile() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public String getSpecialtyRu() { return specialtyRu; }
    public void setSpecialtyRu(String specialtyRu) { this.specialtyRu = specialtyRu; }

    public String getSpecialtyKk() { return specialtyKk; }
    public void setSpecialtyKk(String specialtyKk) { this.specialtyKk = specialtyKk; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public int getConsultationFee() { return consultationFee; }
    public void setConsultationFee(int consultationFee) { this.consultationFee = consultationFee; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getBioRu() { return bioRu; }
    public void setBioRu(String bioRu) { this.bioRu = bioRu; }

    public String getBioKk() { return bioKk; }
    public void setBioKk(String bioKk) { this.bioKk = bioKk; }

    public int getWorkStartHour() { return workStartHour; }
    public void setWorkStartHour(int workStartHour) { this.workStartHour = workStartHour; }

    public int getWorkEndHour() { return workEndHour; }
    public void setWorkEndHour(int workEndHour) { this.workEndHour = workEndHour; }

    public int getSlotDurationMinutes() { return slotDurationMinutes; }
    public void setSlotDurationMinutes(int slotDurationMinutes) { this.slotDurationMinutes = slotDurationMinutes; }

    public String getCity() { return city != null ? city : "Алматы"; }
    public void setCity(String city) { this.city = city; }

    public Clinic getClinic() { return clinic; }
    public void setClinic(Clinic clinic) { this.clinic = clinic; }

    public String getLanguages() { return languages; }
    public void setLanguages(String languages) { this.languages = languages; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
