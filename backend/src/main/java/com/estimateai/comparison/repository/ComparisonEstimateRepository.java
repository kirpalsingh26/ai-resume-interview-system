package com.estimateai.comparison.repository;

import com.estimateai.comparison.domain.ComparisonEstimate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ComparisonEstimateRepository extends JpaRepository<ComparisonEstimate, UUID> {
    List<ComparisonEstimate> findBySessionIdOrderBySortOrder(UUID sessionId);
}
