package com.estimateai.usage.repository;

import com.estimateai.usage.domain.AiUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface AiUsageRepository extends JpaRepository<AiUsage, UUID> {
    long countByUserIdAndCreatedAtGreaterThanEqual(UUID userId, Instant from);

    @Query("select coalesce(sum(u.estimatedCost), 0) from AiUsage u where u.createdAt >= :from")
    BigDecimal sumCostSince(Instant from);
}
