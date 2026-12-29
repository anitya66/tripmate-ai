package com.tripmateai.modules.auth.controller;

import com.tripmateai.common.response.ApiResponse;

import com.tripmateai.modules.auth.dto.AuthResponse;
import com.tripmateai.modules.auth.dto.ForgotPasswordRequest;
import com.tripmateai.modules.auth.dto.LoginRequest;
import com.tripmateai.modules.auth.dto.RefreshTokenRequest;
import com.tripmateai.modules.auth.dto.RegisterRequest;
import com.tripmateai.modules.auth.dto.RegistrationResponse;
import com.tripmateai.modules.auth.dto.ResendOtpRequest;
import com.tripmateai.modules.auth.dto.ResetPasswordRequest;
import com.tripmateai.modules.auth.dto.SessionResponse;
import com.tripmateai.modules.auth.dto.VerifyEmailRequest;
import com.tripmateai.modules.auth.dto.VerifyResetOtpRequest;

import com.tripmateai.modules.auth.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // REGISTER
    @PostMapping("/register")
    public ApiResponse<RegistrationResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        RegistrationResponse response = authService.register(request);

        return new ApiResponse<>(
                true,
                "Registration successful. Email verification required.",
                response
        );
    }

    // LOGIN
    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse response = authService.login(
                request,
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr()
        );

        return new ApiResponse<>(
                true,
                "Login successful.",
                response
        );
    }

    // VERIFY EMAIL
    @PostMapping("/verify-email")
    public ApiResponse<AuthResponse> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse response = authService.verifyEmail(
                request,
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr()
        );

        return new ApiResponse<>(
                true,
                "Email verified successfully. You are now logged in.",
                response
        );
    }

    // RESEND EMAIL VERIFICATION OTP
    @PostMapping("/resend-otp")
    public ApiResponse<String> resendOtp(
            @Valid @RequestBody ResendOtpRequest request
    ) {
        String message = authService.resendVerificationOtp(request.email());

        return new ApiResponse<>(
                true,
                message,
                message
        );
    }

    // FORGOT PASSWORD
    @PostMapping("/forgot-password")
    public ApiResponse<String> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        String message = authService.forgotPassword(request);

        return new ApiResponse<>(
                true,
                message,
                null
        );
    }

    // VERIFY PASSWORD RESET OTP
    @PostMapping("/verify-reset-otp")
    public ApiResponse<String> verifyResetOtp(
            @Valid @RequestBody VerifyResetOtpRequest request
    ) {
        String resetToken = authService.verifyResetOtp(request);

        return new ApiResponse<>(
                true,
                "OTP verified successfully. Use the reset token to set your new password.",
                resetToken
        );
    }

    // RESET PASSWORD
    @PostMapping("/reset-password")
    public ApiResponse<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        String message = authService.resetPassword(request);

        return new ApiResponse<>(
                true,
                message,
                null
        );
    }

    // REFRESH ACCESS TOKEN AND ROTATE REFRESH TOKEN
    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        AuthResponse response = authService.refreshAccessToken(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Token refreshed successfully.",
                        response
                )
        );
    }

    // LOGOUT CURRENT SESSION
    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        authService.logout(request.refreshToken());

        return new ApiResponse<>(
                true,
                "Logged out successfully.",
                null
        );
    }

    // GET ALL ACTIVE SESSIONS
    @GetMapping("/sessions")
    public ApiResponse<List<SessionResponse>> getActiveSessions(
            Authentication authentication
    ) {
        List<SessionResponse> sessions =
                authService.getActiveSessions(authentication.getName());

        return new ApiResponse<>(
                true,
                "Active sessions fetched successfully.",
                sessions
        );
    }

    // REVOKE A SPECIFIC SESSION
    @DeleteMapping("/sessions/{sessionId}")
    public ApiResponse<Void> revokeSession(
            @PathVariable Long sessionId,
            Authentication authentication
    ) {
        authService.revokeSession(
                authentication.getName(),
                sessionId
        );

        return new ApiResponse<>(
                true,
                "Session revoked successfully.",
                null
        );
    }

    // LOGOUT FROM ALL DEVICES
    @DeleteMapping("/sessions")
    public ApiResponse<Void> logoutAllDevices(
            Authentication authentication
    ) {
        authService.logoutAllDevices(authentication.getName());

        return new ApiResponse<>(
                true,
                "Logged out from all devices successfully.",
                null
        );
    }
}