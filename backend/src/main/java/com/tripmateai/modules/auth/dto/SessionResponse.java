package com.tripmateai.modules.auth.dto;

import java.time.LocalDateTime;

public record SessionResponse(
        Long id,
        String deviceInfo,
        String ipAddress,
        LocalDateTime createdAt,
        LocalDateTime lastUsedAt,
        LocalDateTime expiresAt
) {}