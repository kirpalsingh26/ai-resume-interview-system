package com.estimateai.billing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "credit_cost_configs")
public class CreditCostConfig {
    @Id
    private java.util.UUID id;
    @Column(name = "estimate_count", nullable = false)
    private int estimateCount;
    @Column(nullable = false)
    private int credits;

    public int getEstimateCount() { return estimateCount; }
    public int getCredits() { return credits; }
    public void setCredits(int credits) { this.credits = credits; }
}
