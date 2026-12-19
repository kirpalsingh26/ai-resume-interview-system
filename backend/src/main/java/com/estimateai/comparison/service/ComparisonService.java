package com.estimateai.comparison.service;

import com.estimateai.ai.AiModelClient;
import com.estimateai.billing.service.EntitlementService;
import com.estimateai.common.exception.ApiException;
import com.estimateai.comparison.domain.ComparisonEstimate;
import com.estimateai.comparison.domain.ComparisonSession;
import com.estimateai.comparison.engine.ComparisonEngine;
import com.estimateai.comparison.repository.ComparisonEstimateRepository;
import com.estimateai.comparison.repository.ComparisonSessionRepository;
import com.estimateai.comparison.repository.ScoringWeightVersionRepository;
import com.estimateai.estimate.domain.DocumentStatus;
import com.estimateai.estimate.domain.Estimate;
import com.estimateai.estimate.domain.EstimateDocument;
import com.estimateai.estimate.repository.EstimateDocumentRepository;
import com.estimateai.estimate.repository.EstimateRepository;
import com.estimateai.security.AuthenticatedUser;
import com.estimateai.storage.LocalObjectStorage;
import com.estimateai.storage.UploadValidator;
import com.estimateai.usage.domain.AiUsage;
import com.estimateai.usage.repository.AiUsageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ComparisonService {

    private static final Logger log = LoggerFactory.getLogger(ComparisonService.class);

    private final UploadValidator validator;
    private final LocalObjectStorage storage;
    private final EstimateDocumentRepository documents;
    private final EstimateRepository estimates;
    private final ComparisonSessionRepository sessions;
    private final ComparisonEstimateRepository sessionEstimates;
    private final ScoringWeightVersionRepository weights;
    private final EntitlementService entitlements;
    private final AiModelClient ai;
    private final AiUsageRepository usage;

    public ComparisonService(
            UploadValidator validator,
            LocalObjectStorage storage,
            EstimateDocumentRepository documents,
            EstimateRepository estimates,
            ComparisonSessionRepository sessions,
            ComparisonEstimateRepository sessionEstimates,
            ScoringWeightVersionRepository weights,
            EntitlementService entitlements,
            AiModelClient ai,
            AiUsageRepository usage
    ) {
        this.validator = validator;
        this.storage = storage;
        this.documents = documents;
        this.estimates = estimates;
        this.sessions = sessions;
        this.sessionEstimates = sessionEstimates;
        this.weights = weights;
        this.entitlements = entitlements;
        this.ai = ai;
        this.usage = usage;
    }

    @Transactional
    public ComparisonSession create(AuthenticatedUser user, MultipartFile[] files) {
        if (files == null || files.length < 2) {
            throw ApiException.badRequest("MIN_ESTIMATES", "Upload at least two estimates.");
        }
        entitlements.assertEstimateCount(user.getId(), files.length);
        ComparisonSession session = new ComparisonSession();
        session.setUserId(user.getId());
        session.setCompanyId(user.getCompanyId());
        session.setTitle("Comparison of " + files.length + " estimates");
        session.setEstimateCount(files.length);
        session.setStatus("QUEUED");
        session.setProgressStep("Documents uploaded");
        session.setAnalysisPayload(new HashMap<>());
        sessions.save(session);
        var charge = entitlements.consumeComparison(user.getId(), session.getId(), files.length);
        session.setCreditsCharged(charge.creditsCharged());
        session.setQuotaUsed(charge.quotaUsed());
        int order = 0;
        for (MultipartFile file : files) {
            var valid = validator.validate(file);
            try {
                var stored = storage.save(user.getId(), valid.originalFilename(), new java.io.ByteArrayInputStream(valid.bytes()));
                EstimateDocument doc = new EstimateDocument();
                doc.setUserId(user.getId());
                doc.setCompanyId(user.getCompanyId());
                doc.setOriginalFilename(valid.originalFilename());
                doc.setContentType(valid.contentType());
                doc.setExtension(valid.extension());
                doc.setSizeBytes(stored.size());
                doc.setStorageKey(stored.key());
                doc.setChecksumSha256(stored.checksum());
                doc.setStatus(DocumentStatus.STORED);
                documents.save(doc);
                ComparisonEstimate link = new ComparisonEstimate();
                link.setSessionId(session.getId());
                link.setDocumentId(doc.getId());
                link.setSortOrder(order++);
                sessionEstimates.save(link);
            } catch (Exception ex) {
                throw ApiException.badRequest("STORAGE_ERROR", "Unable to store the uploaded file.");
            }
        }
        return session;
    }

    @Async
    public void processAsync(UUID sessionId) {
        try {
            process(sessionId);
        } catch (Exception ex) {
            log.error("Comparison {} failed", sessionId, ex);
            sessions.findById(sessionId).ifPresent(session -> {
                session.setStatus("FAILED");
                session.setErrorMessage(ex.getMessage());
                sessions.save(session);
            });
        }
    }

    @Transactional
    public void process(UUID sessionId) {
        ComparisonSession session = sessions.findById(sessionId).orElseThrow();
        session.setStatus("PROCESSING");
        session.setProgressStep("Reading documents");
        sessions.save(session);
        var links = sessionEstimates.findBySessionIdOrderBySortOrder(sessionId);
        List<Map<String, Object>> payloads = new ArrayList<>();
        int i = 0;
        for (ComparisonEstimate link : links) {
            EstimateDocument doc = documents.findById(link.getDocumentId()).orElseThrow();
            session.setProgressStep("Extracting estimate information (" + (++i) + "/" + links.size() + ")");
            sessions.save(session);
            long start = System.currentTimeMillis();
            Map<String, Object> extracted;
            try {
                byte[] bytes = storage.read(doc.getStorageKey());
                extracted = ai.extract(doc.getOriginalFilename(), bytes, doc.getContentType());
                recordUsage(session.getUserId(), session.getId(), "extract", "local-parser", System.currentTimeMillis() - start, "SUCCESS");
            } catch (Exception ex) {
                recordUsage(session.getUserId(), session.getId(), "extract", "local-parser", System.currentTimeMillis() - start, "FAILED");
                throw new ApiException("AI_UNAVAILABLE", ex.getMessage() == null ? "Document processing failed." : ex.getMessage(), 503);
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> estimateJson = extracted.get("estimate") instanceof Map<?, ?> map
                    ? new HashMap<>((Map<String, Object>) map)
                    : new HashMap<>();
            Estimate estimate = new Estimate();
            estimate.setUserId(session.getUserId());
            estimate.setCompanyId(session.getCompanyId());
            estimate.setDocumentId(doc.getId());
            estimate.setSource("UPLOAD");
            estimate.setPayload(estimateJson);
            estimate.setVendorName(vendorName(estimateJson, doc.getOriginalFilename()));
            estimate.setTitle(estimate.getVendorName());
            estimate.setEstimateNumber(asString(estimateJson.get("estimate_number")));
            estimate.setCurrency(asString(estimateJson.get("currency")) == null ? "INR" : asString(estimateJson.get("currency")));
            estimate.setQuotedTotal(decimal(estimateJson.get("grand_total")));
            estimate.setStatus("EXTRACTED");
            estimates.save(estimate);
            link.setEstimateId(estimate.getId());
            sessionEstimates.save(link);
            doc.setStatus(DocumentStatus.READY);
            documents.save(doc);
            Map<String, Object> snapshot = new LinkedHashMap<>(estimateJson);
            snapshot.put("vendorName", estimate.getVendorName());
            snapshot.put("estimateId", estimate.getId().toString());
            snapshot.put("documentId", doc.getId().toString());
            payloads.add(snapshot);
        }
        session.setProgressStep("Matching products");
        sessions.save(session);
        if (payloads.size() >= 2) {
            try {
                ai.match(payloads.get(0), payloads.get(1));
            } catch (Exception ex) {
                log.warn("Match endpoint failed, continuing with deterministic scoring: {}", ex.getMessage());
            }
        }
        session.setProgressStep("Calculating value score");
        var version = weights.findFirstByActiveTrue().orElseThrow();
        session.setScoringVersion(version.getVersionCode());
        Map<String, Object> analysis = ComparisonEngine.analyze(payloads, version);
        session.setAnalysisPayload(analysis);
        session.setProgressStep("Preparing recommendation");
        session.setStatus("READY");
        sessions.save(session);
    }

    @Transactional(readOnly = true)
    public ComparisonSession requireOwned(UUID id, UUID userId) {
        return sessions.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Comparison"));
    }

    public Map<String, Object> assistant(ComparisonSession session, String question) {
        return ai.assistant(question, session.getAnalysisPayload());
    }

    public Map<String, Object> correctField(UUID userId, UUID estimateId, String field, String value) {
        Estimate estimate = estimates.findByIdAndUserId(estimateId, userId).orElseThrow(() -> ApiException.notFound("Estimate"));
        Map<String, Object> payload = new HashMap<>(estimate.getPayload() == null ? Map.of() : estimate.getPayload());
        Object previous = payload.get(field);
        payload.put(field, value);
        estimate.setPayload(payload);
        estimates.save(estimate);
        return Map.of("originalPrediction", previous, "correctedValue", value, "timestamp", Instant.now().toString());
    }

    private void recordUsage(UUID userId, UUID comparisonId, String type, String model, long latency, String status) {
        AiUsage row = new AiUsage();
        row.setUserId(userId);
        row.setComparisonId(comparisonId);
        row.setRequestType(type);
        row.setProvider("aimodel");
        row.setModel(model);
        row.setLatencyMs((int) latency);
        row.setEstimatedCost(BigDecimal.ZERO);
        row.setStatus(status);
        usage.save(row);
    }

    @SuppressWarnings("unchecked")
    private static String vendorName(Map<String, Object> json, String fallback) {
        Object company = json.get("company");
        if (company instanceof Map<?, ?> map && map.get("name") != null && !map.get("name").toString().isBlank()) {
            return map.get("name").toString();
        }
        return fallback;
    }

    private static String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private static BigDecimal decimal(Object value) {
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.toString());
        } catch (Exception ex) {
            return null;
        }
    }
}
