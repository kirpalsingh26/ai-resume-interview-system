package com.estimateai.company.api;

import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.company.dto.CompanyResponse;
import com.estimateai.company.dto.UpsertCompanyRequest;
import com.estimateai.company.service.CompanyService;
import com.estimateai.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping("/me")
    public ApiSuccessResponse<CompanyResponse> me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiSuccessResponse.of(companyService.current(principal));
    }

    @PutMapping("/me")
    public ApiSuccessResponse<CompanyResponse> upsert(@AuthenticationPrincipal AuthenticatedUser principal,
                                                      @Valid @RequestBody UpsertCompanyRequest request) {
        return ApiSuccessResponse.of(companyService.upsert(principal, request));
    }
}
