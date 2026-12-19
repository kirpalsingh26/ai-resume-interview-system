package com.estimateai.company.dto;

import java.util.UUID;

public record CompanyResponse(
        UUID id,
        String name,
        String legalName,
        String gstin,
        String email,
        String phone,
        String website,
        String brandingName,
        String status
) {}
