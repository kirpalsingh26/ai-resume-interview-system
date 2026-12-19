package com.estimateai.comparison.api;

import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.comparison.domain.ComparisonSession;
import com.estimateai.comparison.service.ComparisonJobRunner;
import com.estimateai.comparison.service.ComparisonService;
import com.estimateai.export.ReportExportService;
import com.estimateai.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/comparisons")
public class ComparisonController {

    private final ComparisonService comparisons;
    private final ComparisonJobRunner jobs;
    private final ReportExportService exports;
    private final com.estimateai.comparison.repository.ComparisonSessionRepository sessions;

    public ComparisonController(
            ComparisonService comparisons,
            ComparisonJobRunner jobs,
            ReportExportService exports,
            com.estimateai.comparison.repository.ComparisonSessionRepository sessions
    ) {
        this.comparisons = comparisons;
        this.jobs = jobs;
        this.exports = exports;
        this.sessions = sessions;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiSuccessResponse<ComparisonSession> create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam("files") MultipartFile[] files
    ) {
        ComparisonSession session = comparisons.create(user, files);
        jobs.run(session.getId());
        return ApiSuccessResponse.of(session);
    }

    @GetMapping
    public ApiSuccessResponse<?> list(@AuthenticationPrincipal AuthenticatedUser user, @RequestParam(defaultValue = "0") int page) {
        return ApiSuccessResponse.of(sessions.findByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(page, 20)));
    }

    @GetMapping("/{id}")
    public ApiSuccessResponse<ComparisonSession> get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiSuccessResponse.of(comparisons.requireOwned(id, user.getId()));
    }

    @GetMapping("/{id}/analysis")
    public ApiSuccessResponse<Map<String, Object>> analysis(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiSuccessResponse.of(comparisons.requireOwned(id, user.getId()).getAnalysisPayload());
    }

    @PostMapping("/{id}/assistant")
    public ApiSuccessResponse<Map<String, Object>> assistant(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody Map<String, String> body
    ) {
        String question = body.getOrDefault("question", "");
        if (question.isBlank()) {
            throw com.estimateai.common.exception.ApiException.badRequest("QUESTION_REQUIRED", "Enter a question.");
        }
        return ApiSuccessResponse.of(comparisons.assistant(comparisons.requireOwned(id, user.getId()), question));
    }

    @GetMapping("/{id}/export.pdf")
    public ResponseEntity<byte[]> pdf(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        var session = comparisons.requireOwned(id, user.getId());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=comparison.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(exports.pdf(session));
    }

    @GetMapping("/{id}/export.xlsx")
    public ResponseEntity<byte[]> xlsx(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        var session = comparisons.requireOwned(id, user.getId());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=comparison.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(exports.excel(session));
    }
}
