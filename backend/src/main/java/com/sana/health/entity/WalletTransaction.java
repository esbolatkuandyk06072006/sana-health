package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "wallet_transactions", indexes = {
    @Index(name = "idx_wtx_wallet", columnList = "wallet_id")
})
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private WalletTransactionType type;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false, length = 300)
    private String description;

    @Column(length = 80)
    private String referenceCode;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public WalletTransaction() {}

    public WalletTransaction(Wallet wallet, WalletTransactionType type, long amount, String description, String referenceCode) {
        this.wallet = wallet;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.referenceCode = referenceCode;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Wallet getWallet() { return wallet; }
    public void setWallet(Wallet wallet) { this.wallet = wallet; }

    public WalletTransactionType getType() { return type; }
    public void setType(WalletTransactionType type) { this.type = type; }

    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = amount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
