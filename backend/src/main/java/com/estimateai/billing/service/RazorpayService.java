package com.estimateai.billing.service;

import com.estimateai.billing.domain.RazorpayOrder;
import com.estimateai.billing.domain.Subscription;
import com.estimateai.billing.domain.SubscriptionStatus;
import com.estimateai.billing.repository.RazorpayOrderRepository;
import com.estimateai.billing.repository.SubscriptionPlanRepository;
import com.estimateai.billing.repository.SubscriptionRepository;
import com.estimateai.common.exception.ApiException;
import com.estimateai.config.AppProperties;
import com.estimateai.security.AuthenticatedUser;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class RazorpayService {

    private final AppProperties properties;
    private final RazorpayOrderRepository orders;
    private final SubscriptionRepository subscriptions;
    private final SubscriptionPlanRepository plans;
    private final CreditLedgerService ledger;

    public RazorpayService(
            AppProperties properties,
            RazorpayOrderRepository orders,
            SubscriptionRepository subscriptions,
            SubscriptionPlanRepository plans,
            CreditLedgerService ledger
    ) {
        this.properties = properties;
        this.orders = orders;
        this.subscriptions = subscriptions;
        this.plans = plans;
        this.ledger = ledger;
    }

    @Transactional
    public Map<String, Object> createOrder(AuthenticatedUser user, String purpose, String planCode, Integer credits) {
        requireConfigured();
        BigDecimal amount = resolveAmount(purpose, planCode, credits);
        int paise = amount.movePointRight(2).intValueExact();
        Map<String, Object> remote = RestClient.create()
                .post()
                .uri("https://api.razorpay.com/v1/orders")
                .headers(h -> h.setBasicAuth(properties.razorpay().keyId(), properties.razorpay().keySecret()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", paise, "currency", "INR", "receipt", "ea-" + UUID.randomUUID()))
                .retrieve()
                .body(Map.class);
        if (remote == null || remote.get("id") == null) {
            throw new ApiException("PAYMENT_PROVIDER_ERROR", "Unable to create a Razorpay order.", 502);
        }
        RazorpayOrder order = new RazorpayOrder();
        order.setUserId(user.getId());
        order.setRazorpayOrderId(remote.get("id").toString());
        order.setPurpose(purpose);
        order.setAmount(amount);
        order.setPlanCode(planCode);
        order.setCredits(credits);
        orders.save(order);
        return Map.of(
                "orderId", order.getRazorpayOrderId(),
                "amount", amount,
                "currency", "INR",
                "keyId", properties.razorpay().keyId()
        );
    }

    @Transactional
    public void verify(AuthenticatedUser user, String orderId, String paymentId, String signature) {
        RazorpayOrder order = orders.findByRazorpayOrderId(orderId).orElseThrow(() -> ApiException.notFound("Order"));
        if (!order.getUserId().equals(user.getId())) {
            throw ApiException.forbidden("This order does not belong to you.");
        }
        String expected = hmac(orderId + "|" + paymentId, properties.razorpay().keySecret());
        if (!expected.equals(signature)) {
            throw ApiException.badRequest("INVALID_SIGNATURE", "Payment signature is invalid.");
        }
        fulfill(order);
    }

    @Transactional
    public void webhook(String payload, String signature) {
        requireConfigured();
        if (properties.razorpay().webhookSecret() == null || properties.razorpay().webhookSecret().isBlank()) {
            throw ApiException.badRequest("WEBHOOK_NOT_CONFIGURED", "Webhook secret is not configured.");
        }
        if (!hmac(payload, properties.razorpay().webhookSecret()).equals(signature)) {
            throw ApiException.badRequest("INVALID_SIGNATURE", "Webhook signature is invalid.");
        }
    }

    private void fulfill(RazorpayOrder order) {
        if ("PAID".equals(order.getStatus())) {
            return;
        }
        order.setStatus("PAID");
        if ("CREDITS".equals(order.getPurpose()) && order.getCredits() != null) {
            ledger.adjust(order.getUserId(), order.getCredits(), "PURCHASE", "RazorpayOrder", order.getId(), "Credit pack");
        }
        if ("SUBSCRIPTION".equals(order.getPurpose()) && order.getPlanCode() != null) {
            var plan = plans.findByCode(order.getPlanCode()).orElseThrow();
            Subscription sub = subscriptions.findByUserIdWithPlan(order.getUserId()).orElseThrow();
            sub.setPlan(plan);
            sub.setStatus(SubscriptionStatus.ACTIVE);
            sub.setCurrentPeriodStart(Instant.now());
            subscriptions.save(sub);
        }
    }

    private BigDecimal resolveAmount(String purpose, String planCode, Integer credits) {
        if ("SUBSCRIPTION".equals(purpose)) {
            return plans.findByCode(planCode).orElseThrow(() -> ApiException.notFound("Plan")).getPriceMonthly();
        }
        if (credits == null || credits <= 0) {
            throw ApiException.badRequest("INVALID_CREDITS", "Credit quantity is required.");
        }
        return BigDecimal.valueOf(credits).multiply(new BigDecimal("10.0000"));
    }

    private void requireConfigured() {
        if (properties.razorpay().keyId() == null || properties.razorpay().keyId().isBlank()
                || properties.razorpay().keySecret() == null || properties.razorpay().keySecret().isBlank()) {
            throw new ApiException("PAYMENTS_NOT_CONFIGURED", "Razorpay keys are not configured on the server.", 503);
        }
    }

    private static String hmac(String value, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
