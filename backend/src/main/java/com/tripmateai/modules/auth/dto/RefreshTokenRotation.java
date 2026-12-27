package com.tripmateai.modules.auth.dto;

public record RefreshTokenRotation(
        Long userId,
        String refreshToken,
        String deviceInfo,
        String ipAddress
) {}