package com.estimateai.billing.api;

import com.estimateai.billing.domain.SubscriptionPlan;
import com.estimateai.billing.dto.PlanResponse;
import com.estimateai.billing.repository.SubscriptionPlanRepository;
import com.estimateai.common.web.ApiSuccessResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/subscriptions")
public class SubscriptionPlanController {

    private final SubscriptionPlanRepository plans;

    public SubscriptionPlanController(SubscriptionPlanRepository plans) {
        this.plans = plans;
    }

    @GetMapping("/plans")
    public ApiSuccessResponse<List<PlanResponse>> plans() {
        List<PlanResponse> data = plans.findByActiveTrueOrderBySortOrderAsc().stream()
                .map(this::toResponse)
                .toList();
        return ApiSuccessResponse.of(data);
    }

    private PlanResponse toResponse(SubscriptionPlan plan) {
        return new PlanResponse(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getDescription(),
                plan.getPriceMonthly(),
                plan.getCurrency(),
                plan.getComparisonsPerPeriod(),
                plan.getPeriod(),
                plan.getMaxEstimatesPerComparison(),
                plan.isAdvancedAnalysis(),
                plan.isEstimateBuilder(),
                plan.isPdfExport(),
                plan.isExcelExport(),
                plan.isTeamFeatures(),
                plan.isCompanyBranding(),
                plan.isAdvancedAnalytics()
        );
    }
}
