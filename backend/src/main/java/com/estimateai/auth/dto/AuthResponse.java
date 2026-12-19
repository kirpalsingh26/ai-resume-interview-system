package com.estimateai.auth.dto;

import com.estimateai.user.dto.UserResponse;

public record AuthResponse(UserResponse user, long accessTokenExpiresInSeconds) {}
