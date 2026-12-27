
package com.tripmateai.modules.auth.controller;

import com.tripmateai.common.response.ApiResponse;
import com.tripmateai.modules.auth.dto.AuthResponse;
import com.tripmateai.modules.auth.dto.LoginRequest;
import com.tripmateai.modules.auth.dto.RegisterRequest;
import com.tripmateai.modules.auth.dto.RegistrationResponse;
import com.tripmateai.modules.auth.dto.ResendOtpRequest;
import com.tripmateai.modules.auth.dto.VerifyEmailRequest;
import com.tripmateai.modules.auth.service.AuthService;
import com.tripmateai.modules.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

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

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
        @Valid @RequestBody LoginRequest request) {

    AuthResponse response = authService.login(request);

    return ResponseEntity.ok(
            new ApiResponse<>(
                    true,
                    "Login successful",
                    response
            )
    );
}


@PostMapping("/verify-email")
public ApiResponse<AuthResponse> verifyEmail(
        @Valid @RequestBody VerifyEmailRequest request
) {
    AuthResponse response = authService.verifyEmail(request);

    return new ApiResponse<>(
            true,
            "Email verified successfully. You are now logged in.",
            response
    );
}
@PostMapping("/resend-otp")
public ApiResponse<String> resendOtp(
        @Valid @RequestBody ResendOtpRequest request
) {
    String message =
            authService.resendVerificationOtp(request.email());

    return new ApiResponse<>(
            true,
            message,
            message
    );
}

}
