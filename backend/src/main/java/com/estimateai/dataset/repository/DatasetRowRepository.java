package com.estimateai.dataset.repository;

import com.estimateai.dataset.domain.DatasetRow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DatasetRowRepository extends JpaRepository<DatasetRow, UUID> {
    List<DatasetRow> findByDatasetIdOrderByRowIndex(UUID datasetId);
}
