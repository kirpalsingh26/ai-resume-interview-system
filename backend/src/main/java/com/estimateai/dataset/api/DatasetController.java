package com.estimateai.dataset.api;

import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.dataset.repository.DatasetRepository;
import com.estimateai.dataset.service.DatasetService;
import com.estimateai.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasets")
public class DatasetController {

    private final DatasetService datasets;
    private final DatasetRepository repo;

    public DatasetController(DatasetService datasets, DatasetRepository repo) {
        this.datasets = datasets;
        this.repo = repo;
    }

    @GetMapping
    public ApiSuccessResponse<?> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiSuccessResponse.of(repo.findByUserIdOrderByCreatedAtDesc(user.getId()));
    }

    @PostMapping
    public ApiSuccessResponse<?> preview(@AuthenticationPrincipal AuthenticatedUser user, @RequestParam("file") MultipartFile file) {
        return ApiSuccessResponse.of(datasets.preview(user, file));
    }

    @PostMapping("/{id}/import")
    public ApiSuccessResponse<?> commit(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @RequestParam Map<String, String> params
    ) {
        params.remove("file");
        return ApiSuccessResponse.of(datasets.commit(user, id, file, params));
    }
}
