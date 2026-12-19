package com.estimateai.estimate.api;

import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.estimate.domain.Estimate;
import com.estimateai.estimate.repository.EstimateRepository;
import com.estimateai.estimate.service.EstimateBuilderService;
import com.estimateai.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/estimates")
public class EstimateController {

    private final EstimateRepository estimates;
    private final EstimateBuilderService builder;

    public EstimateController(EstimateRepository estimates, EstimateBuilderService builder) {
        this.estimates = estimates;
        this.builder = builder;
    }

    @GetMapping
    public ApiSuccessResponse<?> list(@AuthenticationPrincipal AuthenticatedUser user, @RequestParam(defaultValue = "0") int page) {
        return ApiSuccessResponse.of(estimates.findByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(page, 20)));
    }

    @GetMapping("/{id}")
    public ApiSuccessResponse<Estimate> get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiSuccessResponse.of(estimates.findByIdAndUserId(id, user.getId()).orElseThrow());
    }

    @PostMapping("/generate")
    public ApiSuccessResponse<Estimate> generate(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody Map<String, String> body) {
        return ApiSuccessResponse.of(builder.generate(user, body.getOrDefault("prompt", "")));
    }

    @PostMapping
    public ApiSuccessResponse<Estimate> create(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody Map<String, Object> payload) {
        return ApiSuccessResponse.of(builder.upsertManual(user, null, payload));
    }

    @PutMapping("/{id}")
    public ApiSuccessResponse<Estimate> update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody Map<String, Object> payload
    ) {
        return ApiSuccessResponse.of(builder.upsertManual(user, id, payload));
    }
}
