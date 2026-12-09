package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Tokenized bank card reference (PCI-DSS safe: stores ONLY brand + last4 + expiry, NEVER full PAN or CVV).
 */
@Entity
@Table(name = "payment_cards", indexes = {
    @Index(name = "idx_card_user", columnList = "user_id")
})
public class PaymentCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 32)
    private String brand; // KASPI, HALYK, VISA, MASTERCARD, FREEDOM

    @Column(nullable = false, length = 4)
    private String last4;

    @Column(nullable = false, length = 100)
    private String cardHolder;

    @Column(nullable = false)
    private int expiryMonth;

    @Column(nullable = false)
    private int expiryYear;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean isDefault = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public PaymentCard() {}

    public PaymentCard(User user, String brand, String last4, String cardHolder, int expiryMonth, int expiryYear, boolean isDefault) {
        this.user = user;
        this.brand = brand;
        this.last4 = last4;
        this.cardHolder = cardHolder;
        this.expiryMonth = expiryMonth;
        this.expiryYear = expiryYear;
        this.isDefault = isDefault;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getLast4() { return last4; }
    public void setLast4(String last4) { this.last4 = last4; }

    public String getCardHolder() { return cardHolder; }
    public void setCardHolder(String cardHolder) { this.cardHolder = cardHolder; }

    public int getExpiryMonth() { return expiryMonth; }
    public void setExpiryMonth(int expiryMonth) { this.expiryMonth = expiryMonth; }

    public int getExpiryYear() { return expiryYear; }
    public void setExpiryYear(int expiryYear) { this.expiryYear = expiryYear; }

    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean isDefault) { this.isDefault = isDefault; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
