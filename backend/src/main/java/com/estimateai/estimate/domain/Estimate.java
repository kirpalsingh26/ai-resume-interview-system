package com.estimateai.estimate.domain;

import com.estimateai.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "estimates")
public class Estimate extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "company_id")
    private UUID companyId;
    @Column(name = "document_id")
    private UUID documentId;
    @Column(nullable = false)
    private String source;
    @Column(nullable = false)
    private String title;
    @Column(name = "vendor_name")
    private String vendorName;
    @Column(name = "estimate_number")
    private String estimateNumber;
    @Column(nullable = false, length = 3)
    private String currency = "INR";
    @Column(name = "quoted_total", precision = 19, scale = 4)
    private BigDecimal quotedTotal;
    @Column(name = "real_cost", precision = 19, scale = 4)
    private BigDecimal realCost;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Object> payload = new HashMap<>();
    @Column(nullable = false)
    private String status = "DRAFT";

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getCompanyId() { return companyId; }
    public void setCompanyId(UUID companyId) { this.companyId = companyId; }
    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }
    public String getEstimateNumber() { return estimateNumber; }
    public void setEstimateNumber(String estimateNumber) { this.estimateNumber = estimateNumber; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getQuotedTotal() { return quotedTotal; }
    public void setQuotedTotal(BigDecimal quotedTotal) { this.quotedTotal = quotedTotal; }
    public BigDecimal getRealCost() { return realCost; }
    public void setRealCost(BigDecimal realCost) { this.realCost = realCost; }
    public Map<String, Object> getPayload() { return payload; }
    public void setPayload(Map<String, Object> payload) { this.payload = payload; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
