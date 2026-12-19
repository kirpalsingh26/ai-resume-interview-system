package com.estimateai.comparison.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "scoring_weight_versions")
public class ScoringWeightVersion {
    @Id
    private java.util.UUID id;
    @Column(name = "version_code", nullable = false)
    private String versionCode;
    @Column(name = "price_weight", nullable = false, precision = 5, scale = 4)
    private BigDecimal priceWeight;
    @Column(name = "specifications_weight", nullable = false, precision = 5, scale = 4)
    private BigDecimal specificationsWeight;
    @Column(name = "quantity_weight", nullable = false, precision = 5, scale = 4)
    private BigDecimal quantityWeight;
    @Column(name = "warranty_weight", nullable = false, precision = 5, scale = 4)
    private BigDecimal warrantyWeight;
    @Column(name = "support_weight", nullable = false, precision = 5, scale = 4)
    private BigDecimal supportWeight;
    @Column(name = "payment_terms_weight", nullable = false, precision = 5, scale = 4)
    private BigDecimal paymentTermsWeight;
    @Column(name = "delivery_weight", nullable = false, precision = 5, scale = 4)
    private BigDecimal deliveryWeight;
    private boolean active;

    public String getVersionCode() { return versionCode; }
    public BigDecimal getPriceWeight() { return priceWeight; }
    public BigDecimal getSpecificationsWeight() { return specificationsWeight; }
    public BigDecimal getQuantityWeight() { return quantityWeight; }
    public BigDecimal getWarrantyWeight() { return warrantyWeight; }
    public BigDecimal getSupportWeight() { return supportWeight; }
    public BigDecimal getPaymentTermsWeight() { return paymentTermsWeight; }
    public BigDecimal getDeliveryWeight() { return deliveryWeight; }
    public boolean isActive() { return active; }
    public void setVersionCode(String versionCode) { this.versionCode = versionCode; }
    public void setPriceWeight(BigDecimal priceWeight) { this.priceWeight = priceWeight; }
    public void setSpecificationsWeight(BigDecimal specificationsWeight) { this.specificationsWeight = specificationsWeight; }
    public void setQuantityWeight(BigDecimal quantityWeight) { this.quantityWeight = quantityWeight; }
    public void setWarrantyWeight(BigDecimal warrantyWeight) { this.warrantyWeight = warrantyWeight; }
    public void setSupportWeight(BigDecimal supportWeight) { this.supportWeight = supportWeight; }
    public void setPaymentTermsWeight(BigDecimal paymentTermsWeight) { this.paymentTermsWeight = paymentTermsWeight; }
    public void setDeliveryWeight(BigDecimal deliveryWeight) { this.deliveryWeight = deliveryWeight; }
}
