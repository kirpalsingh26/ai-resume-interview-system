package com.estimateai.comparison.repository;

import com.estimateai.comparison.domain.ComparisonSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComparisonSessionRepository extends JpaRepository<ComparisonSession, UUID> {
    Page<ComparisonSession> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    List<ComparisonSession> findTop8ByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<ComparisonSession> findByIdAndUserId(UUID id, UUID userId);
    long countByUserIdAndCreatedAtGreaterThanEqual(UUID userId, Instant from);
    long countByUserIdAndCreatedAtGreaterThanEqualAndIdNot(UUID userId, Instant from, UUID id);
    long countByUserId(UUID userId);
}
