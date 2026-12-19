package com.estimateai.audit.service;

import com.estimateai.audit.domain.AuditLog;
import com.estimateai.audit.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID actorUserId, UUID companyId, String action, String resourceType, String resourceId,
                       HttpServletRequest request, Map<String, Object> metadata) {
        AuditLog log = new AuditLog();
        log.setActorUserId(actorUserId);
        log.setCompanyId(companyId);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        if (request != null) {
            log.setIpAddress(clientIp(request));
            log.setUserAgent(trim(request.getHeader("User-Agent"), 512));
        }
        log.setMetadata(metadata);
        repository.save(log);
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static String trim(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
