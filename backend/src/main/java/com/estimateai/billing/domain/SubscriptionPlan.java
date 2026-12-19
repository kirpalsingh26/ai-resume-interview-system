package com.estimateai.billing.domain;

import com.estimateai.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "subscription_plans")
public class SubscriptionPlan extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    private String description;

    @Column(name = "price_monthly", nullable = false, precision = 19, scale = 4)
    private BigDecimal priceMonthly = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "comparisons_per_period", nullable = false)
    private int comparisonsPerPeriod;

    @Column(nullable = false, length = 16)
    private String period;

    @Column(name = "max_estimates_per_comparison", nullable = false)
    private int maxEstimatesPerComparison;

    @Column(name = "advanced_analysis", nullable = false)
    private boolean advancedAnalysis;

    @Column(name = "estimate_builder", nullable = false)
    private boolean estimateBuilder;

    @Column(name = "pdf_export", nullable = false)
    private boolean pdfExport;

    @Column(name = "excel_export", nullable = false)
    private boolean excelExport;

    @Column(name = "team_features", nullable = false)
    private boolean teamFeatures;

    @Column(name = "company_branding", nullable = false)
    private boolean companyBranding;

    @Column(name = "advanced_analytics", nullable = false)
    private boolean advancedAnalytics;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPriceMonthly() {
        return priceMonthly;
    }

    public void setPriceMonthly(BigDecimal priceMonthly) {
        this.priceMonthly = priceMonthly;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getComparisonsPerPeriod() {
        return comparisonsPerPeriod;
    }

    public void setComparisonsPerPeriod(int comparisonsPerPeriod) {
        this.comparisonsPerPeriod = comparisonsPerPeriod;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public int getMaxEstimatesPerComparison() {
        return maxEstimatesPerComparison;
    }

    public void setMaxEstimatesPerComparison(int maxEstimatesPerComparison) {
        this.maxEstimatesPerComparison = maxEstimatesPerComparison;
    }

    public boolean isAdvancedAnalysis() {
        return advancedAnalysis;
    }

    public void setAdvancedAnalysis(boolean advancedAnalysis) {
        this.advancedAnalysis = advancedAnalysis;
    }

    public boolean isEstimateBuilder() {
        return estimateBuilder;
    }

    public void setEstimateBuilder(boolean estimateBuilder) {
        this.estimateBuilder = estimateBuilder;
    }

    public boolean isPdfExport() {
        return pdfExport;
    }

    public void setPdfExport(boolean pdfExport) {
        this.pdfExport = pdfExport;
    }

    public boolean isExcelExport() {
        return excelExport;
    }

    public void setExcelExport(boolean excelExport) {
        this.excelExport = excelExport;
    }

    public boolean isTeamFeatures() {
        return teamFeatures;
    }

    public void setTeamFeatures(boolean teamFeatures) {
        this.teamFeatures = teamFeatures;
    }

    public boolean isCompanyBranding() {
        return companyBranding;
    }

    public void setCompanyBranding(boolean companyBranding) {
        this.companyBranding = companyBranding;
    }

    public boolean isAdvancedAnalytics() {
        return advancedAnalytics;
    }

    public void setAdvancedAnalytics(boolean advancedAnalytics) {
        this.advancedAnalytics = advancedAnalytics;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
