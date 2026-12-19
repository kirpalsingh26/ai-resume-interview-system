package com.estimateai.dataset.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "dataset_rows")
public class DatasetRow {
    @Id
    @UuidGenerator
    private UUID id;
    @Column(name = "dataset_id", nullable = false)
    private UUID datasetId;
    @Column(name = "row_index", nullable = false)
    private int rowIndex;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Object> payload;

    public void setDatasetId(UUID datasetId) { this.datasetId = datasetId; }
    public void setRowIndex(int rowIndex) { this.rowIndex = rowIndex; }
    public void setPayload(Map<String, Object> payload) { this.payload = payload; }
    public Map<String, Object> getPayload() { return payload; }
    public int getRowIndex() { return rowIndex; }
}
