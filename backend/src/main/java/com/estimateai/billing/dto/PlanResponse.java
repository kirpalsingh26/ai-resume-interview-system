package com.estimateai.billing.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PlanResponse(
        UUID id,
        String code,
        String name,
        String description,
        BigDecimal priceMonthly,
        String currency,
        int comparisonsPerPeriod,
        String period,
        int maxEstimatesPerComparison,
        boolean advancedAnalysis,
        boolean estimateBuilder,
        boolean pdfExport,
        boolean excelExport,
        boolean teamFeatures,
        boolean companyBranding,
        boolean advancedAnalytics
) {}
