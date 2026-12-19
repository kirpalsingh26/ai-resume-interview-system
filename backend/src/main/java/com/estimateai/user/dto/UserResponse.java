package com.estimateai.user.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        boolean emailVerified,
        String status,
        UUID companyId,
        String companyName,
        List<String> roles,
        Instant createdAt
) {}
