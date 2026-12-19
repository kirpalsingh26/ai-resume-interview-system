package com.estimateai.billing.service;

import com.estimateai.billing.domain.SubscriptionPlan;
import com.estimateai.billing.repository.CreditCostConfigRepository;
import com.estimateai.billing.repository.CreditWalletRepository;
import com.estimateai.billing.repository.SubscriptionRepository;
import com.estimateai.common.exception.ApiException;
import com.estimateai.comparison.repository.ComparisonSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.UUID;

@Service
public class EntitlementService {

    private final SubscriptionRepository subscriptions;
    private final ComparisonSessionRepository comparisons;
    private final CreditCostConfigRepository costs;
    private final CreditWalletRepository wallets;
    private final CreditLedgerService ledger;

    public EntitlementService(
            SubscriptionRepository subscriptions,
            ComparisonSessionRepository comparisons,
            CreditCostConfigRepository costs,
            CreditWalletRepository wallets,
            CreditLedgerService ledger
    ) {
        this.subscriptions = subscriptions;
        this.comparisons = comparisons;
        this.costs = costs;
        this.wallets = wallets;
        this.ledger = ledger;
    }

    public SubscriptionPlan requirePlan(UUID userId) {
        return subscriptions.findByUserIdWithPlan(userId)
                .orElseThrow(() -> ApiException.notFound("Subscription"))
                .getPlan();
    }

    public void assertEstimateCount(UUID userId, int count) {
        var plan = requirePlan(userId);
        if (count < 2 || count > 6) {
            throw ApiException.badRequest("INVALID_ESTIMATE_COUNT", "Compare between 2 and 6 estimates.");
        }
        if (count > plan.getMaxEstimatesPerComparison()) {
            throw new ApiException("PLAN_LIMIT", "Your plan allows up to " + plan.getMaxEstimatesPerComparison() + " estimates per comparison.", 403,
                    Map.of("upgrade", true, "buyCredits", true));
        }
    }

    @Transactional
    public ChargeResult consumeComparison(UUID userId, UUID sessionId, int estimateCount) {
        var plan = requirePlan(userId);
        Instant windowStart = windowStart(plan.getPeriod());
        long used = comparisons.countByUserIdAndCreatedAtGreaterThanEqualAndIdNot(userId, windowStart, sessionId);
        boolean withinQuota = used < plan.getComparisonsPerPeriod();
        if (withinQuota) {
            return new ChargeResult(0, true);
        }
        if ("WEEK".equals(plan.getPeriod()) && "FREE".equals(plan.getCode())) {
            int needed = costs.findByEstimateCount(estimateCount).map(c -> c.getCredits()).orElse(5);
            int balance = wallets.findByUserId(userId).map(w -> w.getBalance()).orElse(0);
            if (balance < needed) {
                throw new ApiException("WEEKLY_LIMIT_EXCEEDED",
                        "You have reached your free weekly comparison limit.",
                        402,
                        Map.of("upgradePlan", true, "buyCredits", true, "creditsRequired", needed, "creditsAvailable", balance));
            }
            ledger.adjust(userId, -needed, "COMPARISON_USAGE", "ComparisonSession", sessionId, "Comparison over free quota");
            return new ChargeResult(needed, false);
        }
        int needed = costs.findByEstimateCount(estimateCount).map(c -> c.getCredits()).orElse(5);
        int balance = wallets.findByUserId(userId).map(w -> w.getBalance()).orElse(0);
        if (balance < needed) {
            throw new ApiException("QUOTA_EXCEEDED",
                    "You have used this period's comparisons. Buy credits or wait for renewal.",
                    402,
                    Map.of("buyCredits", true, "creditsRequired", needed, "creditsAvailable", balance));
        }
        ledger.adjust(userId, -needed, "COMPARISON_USAGE", "ComparisonSession", sessionId, "Comparison over plan quota");
        return new ChargeResult(needed, false);
    }

    public static Instant windowStart(String period) {
        var today = Instant.now().atZone(ZoneOffset.UTC).toLocalDate();
        if ("WEEK".equals(period)) {
            return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay().toInstant(ZoneOffset.UTC);
        }
        return today.withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    public record ChargeResult(int creditsCharged, boolean quotaUsed) {}
}
