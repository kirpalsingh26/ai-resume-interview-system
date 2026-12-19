package com.estimateai.billing.api;

import com.estimateai.billing.repository.CreditTransactionRepository;
import com.estimateai.billing.repository.CreditWalletRepository;
import com.estimateai.billing.service.RazorpayService;
import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class BillingController {

    private final CreditWalletRepository wallets;
    private final CreditTransactionRepository transactions;
    private final RazorpayService razorpay;

    public BillingController(
            CreditWalletRepository wallets,
            CreditTransactionRepository transactions,
            RazorpayService razorpay
    ) {
        this.wallets = wallets;
        this.transactions = transactions;
        this.razorpay = razorpay;
    }

    @GetMapping("/api/v1/credits")
    public ApiSuccessResponse<?> credits(@AuthenticationPrincipal AuthenticatedUser user) {
        var wallet = wallets.findByUserId(user.getId()).orElseThrow();
        return ApiSuccessResponse.of(Map.of("id", wallet.getId(), "balance", wallet.getBalance()));
    }

    @GetMapping("/api/v1/credits/transactions")
    public ApiSuccessResponse<?> tx(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiSuccessResponse.of(transactions.findByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, 50)));
    }

    @PostMapping("/api/v1/credits/purchase")
    public ApiSuccessResponse<?> buy(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody Map<String, Integer> body) {
        return ApiSuccessResponse.of(razorpay.createOrder(user, "CREDITS", null, body.getOrDefault("credits", 20)));
    }

    @PostMapping("/api/v1/subscriptions/subscribe")
    public ApiSuccessResponse<?> subscribe(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody Map<String, String> body) {
        return ApiSuccessResponse.of(razorpay.createOrder(user, "SUBSCRIPTION", body.get("planCode"), null));
    }

    @PostMapping("/api/v1/payments/verify")
    public ApiSuccessResponse<Void> verify(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody Map<String, String> body) {
        razorpay.verify(user, body.get("razorpay_order_id"), body.get("razorpay_payment_id"), body.get("razorpay_signature"));
        return ApiSuccessResponse.of(null);
    }

    @PostMapping("/api/v1/razorpay/webhook")
    public ApiSuccessResponse<Void> webhook(
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestBody String payload
    ) {
        razorpay.webhook(payload, signature == null ? "" : signature);
        return ApiSuccessResponse.of(null);
    }
}
