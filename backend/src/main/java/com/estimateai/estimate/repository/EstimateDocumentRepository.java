package com.estimateai.estimate.repository;

import com.estimateai.estimate.domain.EstimateDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EstimateDocumentRepository extends JpaRepository<EstimateDocument, UUID> {
}
