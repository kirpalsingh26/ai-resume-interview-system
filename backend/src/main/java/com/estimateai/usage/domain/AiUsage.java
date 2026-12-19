package com.estimateai.usage.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_usage")
public class AiUsage {

    @Id
    @UuidGenerator
    private UUID id;
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "request_type", nullable = false)
    private String requestType;
    @Column(nullable = false)
    private String provider;
    @Column(nullable = false)
    private String model;
    @Column(name = "latency_ms")
    private Integer latencyMs;
    @Column(name = "estimated_cost", precision = 19, scale = 6)
    private BigDecimal estimatedCost;
    @Column(nullable = false)
    private String status;
    @Column(name = "comparison_id")
    private UUID comparisonId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public void setUserId(UUID userId) { this.userId = userId; }
    public void setRequestType(String requestType) { this.requestType = requestType; }
    public void setProvider(String provider) { this.provider = provider; }
    public void setModel(String model) { this.model = model; }
    public void setLatencyMs(Integer latencyMs) { this.latencyMs = latencyMs; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
    public void setStatus(String status) { this.status = status; }
    public void setComparisonId(UUID comparisonId) { this.comparisonId = comparisonId; }
    public UUID getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
}
