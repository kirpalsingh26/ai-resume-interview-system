package com.estimateai.dataset.repository;

import com.estimateai.dataset.domain.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DatasetRepository extends JpaRepository<Dataset, UUID> {
    List<Dataset> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<Dataset> findByIdAndUserId(UUID id, UUID userId);
}
