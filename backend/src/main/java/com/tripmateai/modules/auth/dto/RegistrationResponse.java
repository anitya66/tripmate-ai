package com.tripmateai.modules.auth.dto;

public record RegistrationResponse(
        String email,
        String message,
        long otpExpiresInMinutes
) {
}