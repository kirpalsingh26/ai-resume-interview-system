package com.estimateai.estimate.service;

import com.estimateai.ai.AiModelClient;
import com.estimateai.common.exception.ApiException;
import com.estimateai.common.money.Money;
import com.estimateai.estimate.domain.Estimate;
import com.estimateai.estimate.repository.EstimateRepository;
import com.estimateai.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class EstimateBuilderService {

    private final AiModelClient ai;
    private final EstimateRepository estimates;

    public EstimateBuilderService(AiModelClient ai, EstimateRepository estimates) {
        this.ai = ai;
        this.estimates = estimates;
    }

    @Transactional
    public Estimate generate(AuthenticatedUser user, String prompt) {
        Map<String, Object> response = ai.generate(prompt);
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = response.get("estimate") instanceof Map<?, ?> map
                ? new HashMap<>((Map<String, Object>) map)
                : new HashMap<>();
        recalculate(payload);
        Estimate estimate = new Estimate();
        estimate.setUserId(user.getId());
        estimate.setCompanyId(user.getCompanyId());
        estimate.setSource("AI");
        estimate.setTitle("Generated estimate");
        estimate.setVendorName("My company");
        estimate.setPayload(payload);
        estimate.setCurrency("INR");
        estimate.setQuotedTotal(decimal(payload.get("grand_total")));
        estimate.setStatus("DRAFT");
        return estimates.save(estimate);
    }

    @Transactional
    public Estimate upsertManual(AuthenticatedUser user, UUID id, Map<String, Object> payload) {
        Estimate estimate = id == null ? new Estimate() :
                estimates.findByIdAndUserId(id, user.getId()).orElseThrow(() -> ApiException.notFound("Estimate"));
        if (id == null) {
            estimate.setUserId(user.getId());
            estimate.setCompanyId(user.getCompanyId());
            estimate.setSource("MANUAL");
            estimate.setTitle(String.valueOf(payload.getOrDefault("title", "Manual estimate")));
        }
        recalculate(payload);
        estimate.setPayload(payload);
        estimate.setVendorName(String.valueOf(payload.getOrDefault("vendorName", "My company")));
        estimate.setQuotedTotal(decimal(payload.get("grand_total")));
        estimate.setStatus("DRAFT");
        return estimates.save(estimate);
    }

    @SuppressWarnings("unchecked")
    public static void recalculate(Map<String, Object> payload) {
        List<Map<String, Object>> items = new ArrayList<>();
        Object rawItems = payload.get("items");
        if (rawItems instanceof List<?> list) {
            for (Object row : list) {
                if (row instanceof Map<?, ?> map) {
                    items.add(new HashMap<>((Map<String, Object>) map));
                }
            }
        }
        BigDecimal subtotal = Money.zero();
        for (Map<String, Object> item : items) {
            BigDecimal qty = nvl(decimal(item.get("quantity")), BigDecimal.ONE);
            BigDecimal price = nvl(decimal(item.get("unit_price")), Money.zero());
            BigDecimal discount = nvl(decimal(item.get("discount")), Money.zero());
            BigDecimal taxRate = nvl(decimal(item.get("tax_rate")), Money.zero());
            BigDecimal line = qty.multiply(price).subtract(discount);
            BigDecimal tax = line.multiply(taxRate).divide(BigDecimal.valueOf(100), 4, java.math.RoundingMode.HALF_UP);
            BigDecimal total = line.add(tax);
            item.put("tax_amount", tax);
            item.put("total", total);
            subtotal = subtotal.add(total);
        }
        payload.put("items", items);
        payload.put("subtotal", subtotal);
        BigDecimal extra = nvl(decimal(payload.get("installation")), Money.zero())
                .add(nvl(decimal(payload.get("transportation")), Money.zero()))
                .add(nvl(decimal(payload.get("other_charges")), Money.zero()))
                .add(nvl(decimal(payload.get("tax")), Money.zero()));
        payload.put("grand_total", subtotal.add(extra));
    }

    private static BigDecimal decimal(Object value) {
        if (value == null || value.toString().isBlank() || "null".equals(value.toString())) return null;
        try { return new BigDecimal(value.toString()); } catch (Exception e) { return null; }
    }

    private static BigDecimal nvl(BigDecimal v, BigDecimal d) { return v == null ? d : v; }
}
