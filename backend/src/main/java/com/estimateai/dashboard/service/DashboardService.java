package com.estimateai.dashboard.service;

import com.estimateai.billing.repository.CreditWalletRepository;
import com.estimateai.billing.repository.SubscriptionRepository;
import com.estimateai.billing.service.EntitlementService;
import com.estimateai.comparison.repository.ComparisonSessionRepository;
import com.estimateai.dashboard.dto.DashboardResponse;
import com.estimateai.estimate.repository.EstimateRepository;
import com.estimateai.security.AuthenticatedUser;
import com.estimateai.usage.repository.AiUsageRepository;
import com.estimateai.user.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class DashboardService {

    private final UserAccountRepository users;
    private final SubscriptionRepository subscriptions;
    private final CreditWalletRepository wallets;
    private final ComparisonSessionRepository comparisons;
    private final EstimateRepository estimates;
    private final AiUsageRepository usage;

    public DashboardService(
            UserAccountRepository users,
            SubscriptionRepository subscriptions,
            CreditWalletRepository wallets,
            ComparisonSessionRepository comparisons,
            EstimateRepository estimates,
            AiUsageRepository usage
    ) {
        this.users = users;
        this.subscriptions = subscriptions;
        this.wallets = wallets;
        this.comparisons = comparisons;
        this.estimates = estimates;
        this.usage = usage;
    }

    @Transactional(readOnly = true)
    public DashboardResponse load(AuthenticatedUser principal) {
        var user = users.findActiveByIdWithRoles(principal.getId()).orElseThrow();
        var subscription = subscriptions.findByUserIdWithPlan(user.getId()).orElseThrow();
        var plan = subscription.getPlan();
        int credits = wallets.findByUserId(user.getId()).map(w -> w.getBalance()).orElse(0);
        Instant window = EntitlementService.windowStart(plan.getPeriod());
        int comparisonsThisWeek = (int) comparisons.countByUserIdAndCreatedAtGreaterThanEqualAndIdNot(
                user.getId(), window, java.util.UUID.fromString("00000000-0000-0000-0000-000000000000"));
        int remaining = Math.max(plan.getComparisonsPerPeriod() - comparisonsThisWeek, 0);
        Instant month = Instant.now().minus(30, ChronoUnit.DAYS);
        return new DashboardResponse(
                user.getFullName(),
                user.isEmailVerified(),
                new DashboardResponse.PlanSummary(
                        plan.getCode(),
                        plan.getName(),
                        plan.getPeriod(),
                        plan.getComparisonsPerPeriod(),
                        plan.getMaxEstimatesPerComparison(),
                        plan.getPriceMonthly(),
                        plan.getCurrency()
                ),
                credits,
                comparisonsThisWeek,
                remaining,
                (int) estimates.countByUserId(user.getId()),
                (int) usage.countByUserIdAndCreatedAtGreaterThanEqual(user.getId(), month),
                comparisons.findTop8ByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                        .map(c -> new DashboardResponse.ActivityItem(c.getId().toString(), c.getTitle(), c.getStatus(), c.getCreatedAt().toString()))
                        .toList(),
                estimates.findTop8ByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                        .map(e -> new DashboardResponse.ActivityItem(e.getId().toString(), e.getTitle(), e.getStatus(), e.getCreatedAt().toString()))
                        .toList()
        );
    }
}
