package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 12)
    private String iin;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 140)
    private String fullName;

    @Column(length = 40)
    private String phone;

    private LocalDate birthDate;

    @Column(length = 16)
    private String gender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(length = 500)
    private String avatarUrl;

    @Column(nullable = false, length = 8)
    private String preferredLanguage = "ru";

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean twoFactorEnabled = false;

    @Column(length = 128)
    private String twoFactorSecret;

    @Column(columnDefinition = "TEXT")
    private String backupCodes;

    @Column(length = 80)
    private String city = "Алматы";

    @Column(length = 200)
    private String attachedClinic = "Городская поликлиника №4";

    @Column(length = 40)
    private String osmsStatus = "ЗАСТРАХОВАН";

    @Column(columnDefinition = "TEXT")
    private String familyMembersJson;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public User() {}

    public User(String email, String passwordHash, String fullName, String phone, Role role, String avatarUrl) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
        this.avatarUrl = avatarUrl;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getIin() { return iin; }
    public void setIin(String iin) { this.iin = iin; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }

    public boolean isTwoFactorEnabled() { return twoFactorEnabled; }
    public void setTwoFactorEnabled(boolean twoFactorEnabled) { this.twoFactorEnabled = twoFactorEnabled; }

    public String getTwoFactorSecret() { return twoFactorSecret; }
    public void setTwoFactorSecret(String twoFactorSecret) { this.twoFactorSecret = twoFactorSecret; }

    public String getBackupCodes() { return backupCodes; }
    public void setBackupCodes(String backupCodes) { this.backupCodes = backupCodes; }

    public String getCity() { return city != null ? city : "Алматы"; }
    public void setCity(String city) { this.city = city; }

    public String getAttachedClinic() { return attachedClinic != null ? attachedClinic : "Городская поликлиника №4"; }
    public void setAttachedClinic(String attachedClinic) { this.attachedClinic = attachedClinic; }

    public String getOsmsStatus() { return osmsStatus != null ? osmsStatus : "ЗАСТРАХОВАН"; }
    public void setOsmsStatus(String osmsStatus) { this.osmsStatus = osmsStatus; }

    public String getFamilyMembersJson() { return familyMembersJson; }
    public void setFamilyMembersJson(String familyMembersJson) { this.familyMembersJson = familyMembersJson; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
