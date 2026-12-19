package com.estimateai.comparison.engine;

import com.estimateai.common.money.Money;
import com.estimateai.comparison.domain.ScoringWeightVersion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Deterministic comparison, real-cost, and value scoring. AI is not used for money or scores.
 */
public final class ComparisonEngine {

    private ComparisonEngine() {}

    @SuppressWarnings("unchecked")
    public static Map<String, Object> analyze(List<Map<String, Object>> estimates, ScoringWeightVersion weights) {
        List<Map<String, Object>> vendors = new ArrayList<>();
        for (Map<String, Object> estimate : estimates) {
            vendors.add(realCost(estimate));
        }
        List<Map<String, Object>> scores = score(vendors, weights);
        Map<String, Object> recommendations = recommend(vendors, scores);
        List<Map<String, Object>> risks = risks(vendors);
        List<String> missing = missingItems(vendors);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("estimates", vendors);
        out.put("scores", scores);
        out.put("recommendations", recommendations);
        out.put("risks", risks);
        out.put("missingItems", missing);
        out.put("scoringVersion", weights.getVersionCode());
        out.put("disclaimer", "AI extracts text. Totals, real cost, and scores are calculated by the billing backend.");
        return out;
    }

    public static Map<String, Object> realCost(Map<String, Object> estimate) {
        Map<String, Object> copy = new LinkedHashMap<>(estimate);
        Line quoted = line(estimate.get("grand_total"), estimate.get("quotedTotal"));
        Line install = line(estimate.get("installation"), null);
        Line transport = line(estimate.get("transportation"), null);
        Line tax = line(estimate.get("tax"), null);
        Line other = line(estimate.get("other_charges"), estimate.get("otherCharges"));
        BigDecimal confirmed = Money.zero();
        BigDecimal estimated = Money.zero();
        confirmed = addIf(confirmed, quoted, "CONFIRMED");
        estimated = addIf(estimated, quoted, "ESTIMATED");
        confirmed = addIf(confirmed, install, "CONFIRMED");
        estimated = addIf(estimated, install, "ESTIMATED");
        confirmed = addIf(confirmed, transport, "CONFIRMED");
        estimated = addIf(estimated, transport, "ESTIMATED");
        confirmed = addIf(confirmed, tax, "CONFIRMED");
        estimated = addIf(estimated, tax, "ESTIMATED");
        confirmed = addIf(confirmed, other, "CONFIRMED");
        estimated = addIf(estimated, other, "ESTIMATED");
        BigDecimal real = confirmed.add(estimated);
        copy.put("quotedTotal", quoted.value);
        copy.put("quotedProvenance", quoted.provenance);
        copy.put("installation", labeled(install));
        copy.put("transportation", labeled(transport));
        copy.put("tax", labeled(tax));
        copy.put("otherCharges", labeled(other));
        copy.put("realCost", real);
        copy.put("realCostBreakdown", Map.of(
                "confirmed", confirmed,
                "estimated", estimated,
                "notProvided", List.of(namesMissing(install, transport, tax, quoted))
        ));
        copy.put("vendorName", str(estimate.get("vendorName"), str(nested(estimate, "company", "name"), "Unknown vendor")));
        copy.put("warranty", str(estimate.get("warranty"), "Not provided in estimate"));
        copy.put("support", str(estimate.get("support"), "Not provided in estimate"));
        copy.put("delivery", str(estimate.get("delivery"), "Not provided in estimate"));
        copy.put("paymentTerms", str(estimate.get("payment_terms"), str(estimate.get("paymentTerms"), "Not provided in estimate")));
        copy.put("items", estimate.getOrDefault("items", List.of()));
        return copy;
    }

    private static List<Map<String, Object>> score(List<Map<String, Object>> vendors, ScoringWeightVersion weights) {
        BigDecimal minCost = vendors.stream()
                .map(v -> (BigDecimal) v.get("realCost"))
                .filter(v -> v != null && v.compareTo(BigDecimal.ZERO) > 0)
                .min(BigDecimal::compareTo)
                .orElse(null);
        List<Map<String, Object>> scores = new ArrayList<>();
        for (Map<String, Object> vendor : vendors) {
            BigDecimal priceScore = priceScore((BigDecimal) vendor.get("realCost"), minCost);
            BigDecimal specScore = specScore(vendor);
            BigDecimal qtyScore = quantityScore(vendor);
            BigDecimal warrantyScore = textScore(str(vendor.get("warranty"), ""), true);
            BigDecimal supportScore = textScore(str(vendor.get("support"), ""), false);
            BigDecimal paymentScore = paymentScore(str(vendor.get("paymentTerms"), ""));
            BigDecimal deliveryScore = textScore(str(vendor.get("delivery"), ""), false);
            BigDecimal total = Money.zero()
                    .add(priceScore.multiply(weights.getPriceWeight()))
                    .add(specScore.multiply(weights.getSpecificationsWeight()))
                    .add(qtyScore.multiply(weights.getQuantityWeight()))
                    .add(warrantyScore.multiply(weights.getWarrantyWeight()))
                    .add(supportScore.multiply(weights.getSupportWeight()))
                    .add(paymentScore.multiply(weights.getPaymentTermsWeight()))
                    .add(deliveryScore.multiply(weights.getDeliveryWeight()))
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("vendorName", vendor.get("vendorName"));
            row.put("total", total);
            row.put("components", Map.of(
                    "price", priceScore,
                    "specifications", specScore,
                    "quantity", qtyScore,
                    "warranty", warrantyScore,
                    "support", supportScore,
                    "paymentTerms", paymentScore,
                    "delivery", deliveryScore
            ));
            scores.add(row);
            vendor.put("overallScore", total);
        }
        return scores;
    }

    private static Map<String, Object> recommend(List<Map<String, Object>> vendors, List<Map<String, Object>> scores) {
        Map<String, Object> rec = new LinkedHashMap<>();
        rec.put("bestOverallValue", pick(vendors, Comparator.<Map<String, Object>, BigDecimal>comparing(v -> nvl((BigDecimal) v.get("overallScore"))).reversed(), "Highest explainable value score"));
        rec.put("cheapest", pick(vendors, Comparator.<Map<String, Object>, BigDecimal>comparing(v -> nvl((BigDecimal) v.get("realCost"))), "Lowest estimated real cost among provided figures"));
        rec.put("bestQuality", pick(vendors, Comparator.comparing((Map<String, Object> v) -> specScore(v)).reversed(), "More complete specifications"));
        rec.put("bestWarranty", pick(vendors, Comparator.comparing((Map<String, Object> v) -> warrantyYears(str(v.get("warranty"), ""))).reversed(), "Longest detected warranty period"));
        rec.put("lowestRisk", pick(vendors, Comparator.comparingInt(ComparisonEngine::riskCount), "Fewer missing fields and unclear charges"));
        rec.put("bestLongTermValue", pick(vendors, Comparator.comparing((Map<String, Object> v) ->
                nvl((BigDecimal) v.get("overallScore")).add(BigDecimal.valueOf(warrantyYears(str(v.get("warranty"), "")))))
                .reversed(), "Score plus warranty duration"));
        rec.put("scores", scores);
        return rec;
    }

    private static Map<String, Object> pick(List<Map<String, Object>> vendors, Comparator<Map<String, Object>> cmp, String why) {
        Map<String, Object> best = vendors.stream().sorted(cmp).findFirst().orElse(Map.of());
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("vendorName", best.get("vendorName"));
        card.put("score", best.get("overallScore"));
        card.put("realCost", best.get("realCost"));
        card.put("reason", why);
        card.put("advantages", List.of(why));
        card.put("disadvantages", missingFor(best));
        card.put("risks", risks(List.of(best)));
        card.put("tradeoffs", "Compare real cost and missing terms before accepting.");
        card.put("evidence", Map.of("quotedTotal", best.get("quotedTotal"), "warranty", best.get("warranty")));
        return card;
    }

    private static List<Map<String, Object>> risks(List<Map<String, Object>> vendors) {
        List<Map<String, Object>> risks = new ArrayList<>();
        for (Map<String, Object> vendor : vendors) {
            if (isMissing(str(vendor.get("warranty"), ""))) {
                risks.add(risk(vendor, "Low or missing warranty"));
            }
            if (vendor.get("quotedTotal") == null) {
                risks.add(risk(vendor, "Quoted total not provided"));
            }
            Map<String, Object> install = asMap(vendor.get("installation"));
            if (install != null && "NOT_PROVIDED".equals(install.get("provenance"))) {
                risks.add(risk(vendor, "Installation charges unclear"));
            }
            String payment = str(vendor.get("paymentTerms"), "").toLowerCase(Locale.ROOT);
            if (payment.contains("100%") || payment.contains("advance 80") || payment.contains("90%")) {
                risks.add(risk(vendor, "High advance payment"));
            }
        }
        return risks;
    }

    private static List<String> missingItems(List<Map<String, Object>> vendors) {
        Map<String, Integer> freq = new HashMap<>();
        for (Map<String, Object> vendor : vendors) {
            for (String name : itemNames(vendor)) {
                freq.merge(name, 1, Integer::sum);
            }
        }
        List<String> missing = new ArrayList<>();
        for (var entry : freq.entrySet()) {
            if (entry.getValue() < vendors.size()) {
                missing.add(entry.getKey() + " is missing from one or more estimates");
            }
        }
        return missing;
    }

    @SuppressWarnings("unchecked")
    private static List<String> itemNames(Map<String, Object> vendor) {
        Object items = vendor.get("items");
        if (!(items instanceof List<?> list)) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (Object row : list) {
            if (row instanceof Map<?, ?> map) {
                Object name = map.get("normalized_name");
                if (name == null) name = map.get("name");
                if (name != null) names.add(name.toString().toLowerCase(Locale.ROOT));
            }
        }
        return names;
    }

    private static BigDecimal priceScore(BigDecimal cost, BigDecimal min) {
        if (cost == null || cost.compareTo(BigDecimal.ZERO) <= 0 || min == null) {
            return new BigDecimal("0.40");
        }
        return min.divide(cost, 4, RoundingMode.HALF_UP).min(BigDecimal.ONE);
    }

    private static BigDecimal specScore(Map<String, Object> vendor) {
        int present = 0;
        for (String key : List.of("warranty", "support", "delivery", "paymentTerms")) {
            if (!isMissing(str(vendor.get(key), ""))) present++;
        }
        present += Math.min(itemNames(vendor).size(), 6);
        return BigDecimal.valueOf(Math.min(1.0, present / 10.0)).setScale(4, RoundingMode.HALF_UP);
    }

    private static BigDecimal quantityScore(Map<String, Object> vendor) {
        int n = itemNames(vendor).size();
        if (n == 0) return new BigDecimal("0.2000");
        return BigDecimal.valueOf(Math.min(1.0, n / 8.0)).setScale(4, RoundingMode.HALF_UP);
    }

    private static BigDecimal textScore(String value, boolean warranty) {
        if (isMissing(value)) return new BigDecimal("0.2000");
        if (warranty) {
            int years = warrantyYears(value);
            return BigDecimal.valueOf(Math.min(1.0, years / 5.0)).setScale(4, RoundingMode.HALF_UP);
        }
        return new BigDecimal("0.8000");
    }

    private static BigDecimal paymentScore(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        if (isMissing(value)) return new BigDecimal("0.3000");
        if (lower.contains("100%") || lower.contains("full advance")) return new BigDecimal("0.2000");
        if (lower.contains("50%") || lower.contains("milestone")) return new BigDecimal("0.7500");
        return new BigDecimal("0.6000");
    }

    private static int warrantyYears(String value) {
        var matcher = java.util.regex.Pattern.compile("(\\d+)\\s*year").matcher(value.toLowerCase(Locale.ROOT));
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : (isMissing(value) ? 0 : 1);
    }

    private static int riskCount(Map<String, Object> vendor) {
        return risks(List.of(vendor)).size();
    }

    private static List<String> missingFor(Map<String, Object> vendor) {
        List<String> missing = new ArrayList<>();
        if (isMissing(str(vendor.get("warranty"), ""))) missing.add("Warranty not provided in estimate");
        if (vendor.get("quotedTotal") == null) missing.add("Quoted total missing");
        return missing;
    }

    private static Map<String, Object> risk(Map<String, Object> vendor, String summary) {
        return Map.of("vendorName", vendor.get("vendorName"), "summary", summary, "severity", "medium");
    }

    private static boolean isMissing(String value) {
        return value == null || value.isBlank() || value.equalsIgnoreCase("Not provided in estimate");
    }

    private static Line line(Object primary, Object secondary) {
        Object raw = primary != null ? primary : secondary;
        if (raw == null || "".equals(raw) || "null".equals(String.valueOf(raw))) {
            return new Line(null, "NOT_PROVIDED");
        }
        try {
            return new Line(new BigDecimal(raw.toString()).setScale(4, RoundingMode.HALF_UP), "CONFIRMED");
        } catch (Exception ex) {
            return new Line(null, "REQUIRES_VERIFICATION");
        }
    }

    private static BigDecimal addIf(BigDecimal acc, Line line, String provenance) {
        if (line.value != null && provenance.equals(line.provenance)) {
            return acc.add(line.value);
        }
        return acc;
    }

    private static Map<String, Object> labeled(Line line) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("value", line.value);
        map.put("provenance", line.provenance);
        return map;
    }

    private static List<String> namesMissing(Line... lines) {
        // placeholder list of missing money fields
        return List.of();
    }

    private static String str(Object value, String fallback) {
        return value == null || value.toString().isBlank() ? fallback : value.toString();
    }

    @SuppressWarnings("unchecked")
    private static String nested(Map<String, Object> map, String a, String b) {
        Object nested = map.get(a);
        if (nested instanceof Map<?, ?> m) {
            Object v = m.get(b);
            return v == null ? "" : v.toString();
        }
        return "";
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> m ? (Map<String, Object>) m : null;
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? Money.zero() : value;
    }

    private record Line(BigDecimal value, String provenance) {}
}
