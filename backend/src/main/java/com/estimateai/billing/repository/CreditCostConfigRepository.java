package com.estimateai.billing.repository;

import com.estimateai.billing.domain.CreditCostConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CreditCostConfigRepository extends JpaRepository<CreditCostConfig, UUID> {
    Optional<CreditCostConfig> findByEstimateCount(int estimateCount);
}
