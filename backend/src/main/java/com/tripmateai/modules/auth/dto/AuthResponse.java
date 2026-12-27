package com.tripmateai.modules.auth.dto;

import com.tripmateai.modules.user.dto.UserResponse;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserResponse user
) {
}