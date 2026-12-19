package com.estimateai.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        String fullName,
        boolean emailVerified,
        PlanSummary plan,
        int availableCredits,
        int comparisonsThisWeek,
        int remainingComparisons,
        int totalEstimates,
        int aiRequestsThisMonth,
        List<ActivityItem> recentComparisons,
        List<ActivityItem> recentEstimates
) {
    public record PlanSummary(
            String code,
            String name,
            String period,
            int comparisonsPerPeriod,
            int maxEstimatesPerComparison,
            BigDecimal priceMonthly,
            String currency
    ) {}

    public record ActivityItem(String id, String title, String status, String createdAt) {}
}
