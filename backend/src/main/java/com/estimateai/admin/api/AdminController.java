package com.estimateai.admin.api;

import com.estimateai.billing.repository.CreditWalletRepository;
import com.estimateai.billing.repository.SubscriptionPlanRepository;
import com.estimateai.billing.repository.SubscriptionRepository;
import com.estimateai.billing.service.CreditLedgerService;
import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.company.repository.CompanyRepository;
import com.estimateai.comparison.repository.ComparisonSessionRepository;
import com.estimateai.user.repository.UserAccountRepository;
import com.estimateai.usage.repository.AiUsageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminController {

    private final UserAccountRepository users;
    private final CompanyRepository companies;
    private final SubscriptionPlanRepository plans;
    private final SubscriptionRepository subscriptions;
    private final ComparisonSessionRepository comparisons;
    private final AiUsageRepository usage;
    private final CreditLedgerService ledger;
    private final CreditWalletRepository wallets;

    public AdminController(
            UserAccountRepository users,
            CompanyRepository companies,
            SubscriptionPlanRepository plans,
            SubscriptionRepository subscriptions,
            ComparisonSessionRepository comparisons,
            AiUsageRepository usage,
            CreditLedgerService ledger,
            CreditWalletRepository wallets
    ) {
        this.users = users;
        this.companies = companies;
        this.plans = plans;
        this.subscriptions = subscriptions;
        this.comparisons = comparisons;
        this.usage = usage;
        this.ledger = ledger;
        this.wallets = wallets;
    }

    @GetMapping("/dashboard")
    public ApiSuccessResponse<?> dashboard() {
        Instant month = Instant.now().minus(30, ChronoUnit.DAYS);
        Instant day = Instant.now().minus(1, ChronoUnit.DAYS);
        return ApiSuccessResponse.of(Map.of(
                "totalUsers", users.count(),
                "companies", companies.count(),
                "comparisons", comparisons.count(),
                "plans", plans.count(),
                "aiCostToday", usage.sumCostSince(day),
                "aiCostMonth", usage.sumCostSince(month)
        ));
    }

    @GetMapping("/users")
    public ApiSuccessResponse<?> users() {
        return ApiSuccessResponse.of(users.findAll(PageRequest.of(0, 50)));
    }

    @GetMapping("/plans")
    public ApiSuccessResponse<?> plans() {
        return ApiSuccessResponse.of(plans.findAll());
    }

    @GetMapping("/subscriptions")
    public ApiSuccessResponse<?> subscriptions() {
        return ApiSuccessResponse.of(subscriptions.findAll(PageRequest.of(0, 50)));
    }

    @PostMapping("/credits/adjust")
    public ApiSuccessResponse<?> adjust(@RequestBody Map<String, Object> body) {
        UUID userId = UUID.fromString(body.get("userId").toString());
        int amount = Integer.parseInt(body.get("amount").toString());
        int balance = ledger.adjust(userId, amount, "ADMIN_ADJUSTMENT", "Admin", null, String.valueOf(body.getOrDefault("notes", "")));
        return ApiSuccessResponse.of(Map.of("balance", balance, "wallet", wallets.findByUserId(userId).orElseThrow().getId()));
    }
}
