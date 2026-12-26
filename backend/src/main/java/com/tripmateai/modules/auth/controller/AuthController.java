
package com.tripmateai.modules.auth.controller;

import com.tripmateai.common.response.ApiResponse;
import com.tripmateai.modules.auth.dto.AuthResponse;
import com.tripmateai.modules.auth.dto.LoginRequest;
import com.tripmateai.modules.auth.dto.RegisterRequest;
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
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        UserResponse response = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "User registered successfully",
                        response
                ));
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
}
