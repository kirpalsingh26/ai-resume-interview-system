package com.estimateai.estimate.repository;

import com.estimateai.estimate.domain.Estimate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EstimateRepository extends JpaRepository<Estimate, UUID> {
    Page<Estimate> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    List<Estimate> findTop8ByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<Estimate> findByIdAndUserId(UUID id, UUID userId);
    long countByUserId(UUID userId);
}
