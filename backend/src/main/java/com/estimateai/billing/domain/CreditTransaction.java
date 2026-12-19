package com.estimateai.billing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_transactions")
public class CreditTransaction {

    @Id
    @UuidGenerator
    private UUID id;
    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(nullable = false)
    private String type;
    @Column(nullable = false)
    private int amount;
    @Column(name = "balance_after", nullable = false)
    private int balanceAfter;
    @Column(name = "reference_type")
    private String referenceType;
    @Column(name = "reference_id")
    private UUID referenceId;
    private String notes;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public void setWalletId(UUID walletId) { this.walletId = walletId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public void setType(String type) { this.type = type; }
    public void setAmount(int amount) { this.amount = amount; }
    public void setBalanceAfter(int balanceAfter) { this.balanceAfter = balanceAfter; }
    public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
    public void setReferenceId(UUID referenceId) { this.referenceId = referenceId; }
    public void setNotes(String notes) { this.notes = notes; }
    public UUID getId() { return id; }
    public int getAmount() { return amount; }
    public String getType() { return type; }
    public int getBalanceAfter() { return balanceAfter; }
    public Instant getCreatedAt() { return createdAt; }
}
