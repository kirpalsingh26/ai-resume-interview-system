package com.estimateai.comparison.repository;

import com.estimateai.comparison.domain.ScoringWeightVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ScoringWeightVersionRepository extends JpaRepository<ScoringWeightVersion, UUID> {
    Optional<ScoringWeightVersion> findFirstByActiveTrue();
}
