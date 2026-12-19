package com.estimateai.comparison.domain;

import com.estimateai.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "comparison_sessions")
public class ComparisonSession extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "company_id")
    private UUID companyId;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false)
    private String status = "QUEUED";
    @Column(name = "progress_step")
    private String progressStep;
    @Column(name = "estimate_count", nullable = false)
    private int estimateCount;
    @Column(name = "credits_charged", nullable = false)
    private int creditsCharged;
    @Column(name = "quota_used", nullable = false)
    private boolean quotaUsed;
    @Column(name = "scoring_version")
    private String scoringVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "analysis_payload", nullable = false)
    private Map<String, Object> analysisPayload = new HashMap<>();
    @Column(name = "error_message")
    private String errorMessage;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getCompanyId() { return companyId; }
    public void setCompanyId(UUID companyId) { this.companyId = companyId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getProgressStep() { return progressStep; }
    public void setProgressStep(String progressStep) { this.progressStep = progressStep; }
    public int getEstimateCount() { return estimateCount; }
    public void setEstimateCount(int estimateCount) { this.estimateCount = estimateCount; }
    public int getCreditsCharged() { return creditsCharged; }
    public void setCreditsCharged(int creditsCharged) { this.creditsCharged = creditsCharged; }
    public boolean isQuotaUsed() { return quotaUsed; }
    public void setQuotaUsed(boolean quotaUsed) { this.quotaUsed = quotaUsed; }
    public String getScoringVersion() { return scoringVersion; }
    public void setScoringVersion(String scoringVersion) { this.scoringVersion = scoringVersion; }
    public Map<String, Object> getAnalysisPayload() { return analysisPayload; }
    public void setAnalysisPayload(Map<String, Object> analysisPayload) { this.analysisPayload = analysisPayload; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
