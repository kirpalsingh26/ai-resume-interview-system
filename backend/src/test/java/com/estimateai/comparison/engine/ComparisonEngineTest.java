package com.estimateai.comparison.engine;

import com.estimateai.comparison.domain.ScoringWeightVersion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ComparisonEngineTest {

    @Test
    void producesDeterministicScoresAndRecommendations() {
        ScoringWeightVersion weights = new ScoringWeightVersion();
        weights.setVersionCode("v1");
        weights.setPriceWeight(new BigDecimal("0.30"));
        weights.setSpecificationsWeight(new BigDecimal("0.20"));
        weights.setQuantityWeight(new BigDecimal("0.15"));
        weights.setWarrantyWeight(new BigDecimal("0.15"));
        weights.setSupportWeight(new BigDecimal("0.10"));
        weights.setPaymentTermsWeight(new BigDecimal("0.05"));
        weights.setDeliveryWeight(new BigDecimal("0.05"));
        Map<String, Object> a = Map.of(
                "vendorName", "A",
                "grand_total", "100000",
                "warranty", "1 year",
                "items", List.of(Map.of("name", "AC"))
        );
        Map<String, Object> b = Map.of(
                "vendorName", "B",
                "grand_total", "80000",
                "warranty", "5 years",
                "items", List.of(Map.of("name", "AC"), Map.of("name", "Install"))
        );
        Map<String, Object> analysis = ComparisonEngine.analyze(List.of(a, b), weights);
        assertThat(analysis.get("scores")).isInstanceOf(List.class);
        assertThat(analysis.get("recommendations")).isInstanceOf(Map.class);
        assertThat(analysis.get("scoringVersion")).isEqualTo("v1");
    }
}
