package com.estimateai.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpsertCompanyRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 255) String legalName,
        @Size(max = 32) String gstin,
        @Size(max = 255) String email,
        @Size(max = 40) String phone,
        @Size(max = 255) String website,
        @Size(max = 180) String brandingName
) {}
