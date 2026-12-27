
package com.tripmateai.modules.auth.service;

import com.tripmateai.modules.auth.dto.AuthResponse;
import com.tripmateai.modules.auth.dto.LoginRequest;
import com.tripmateai.modules.auth.dto.RegisterRequest;
import com.tripmateai.modules.auth.dto.RegistrationResponse;
import com.tripmateai.modules.auth.dto.VerifyEmailRequest;
import com.tripmateai.modules.auth.entity.OtpPurpose;
import com.tripmateai.modules.auth.security.JwtService;
import com.tripmateai.modules.user.dto.UserResponse;
import com.tripmateai.modules.user.entity.User;
import com.tripmateai.modules.user.repository.UserRepository;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final OtpService otpService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            OtpService otpService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.otpService = otpService;
    }

    // REGISTER USER AND SEND EMAIL VERIFICATION OTP
    @Transactional
    public RegistrationResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException(
                    "Email is already registered"
            );
        }

        User user = new User();

        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setEmail(request.email());

        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        // User must verify email before login.
        user.setEmailVerified(false);

        User savedUser = userRepository.save(user);

        // Generate and send email verification OTP.
        otpService.generateAndSendOtp(
                savedUser.getEmail(),
                OtpPurpose.EMAIL_VERIFICATION
        );

        return new RegistrationResponse(
                savedUser.getEmail(),
                "Registration successful. Please verify your email using the OTP sent to you.",
                5
        );
    }

    // LOGIN USER AND GENERATE JWT
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid credentials")
                );

        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername(user.getEmail())
                        .password(user.getPasswordHash())
                        .authorities("ROLE_USER")
                        .build();

        String token = jwtService.generateToken(userDetails);

        UserResponse userResponse = new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpiration(),
                userResponse
        );
    }


@Transactional(noRollbackFor = IllegalArgumentException.class)
public AuthResponse verifyEmail(VerifyEmailRequest request) {

    // Verify the registration OTP.
    otpService.verifyOtp(
            request.email(),
            request.otp(),
            OtpPurpose.EMAIL_VERIFICATION
    );

    // Find the registered user.
    User user = userRepository.findByEmail(request.email())
            .orElseThrow(() ->
                    new IllegalArgumentException(
                            "User not found."
                    )
            );

    if (user.isEmailVerified()) {
        throw new IllegalArgumentException(
                "Email is already verified."
        );
    }

    // Activate the user's account.
    user.setEmailVerified(true);
    userRepository.save(user);

    // Generate JWT after successful verification.
    UserDetails userDetails =
            org.springframework.security.core.userdetails.User
                    .withUsername(user.getEmail())
                    .password(user.getPasswordHash())
                    .authorities("ROLE_USER")
                    .build();

    String token = jwtService.generateToken(userDetails);

    UserResponse userResponse = new UserResponse(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.getCreatedAt(),
            user.getUpdatedAt()
    );

    return new AuthResponse(
            token,
            "Bearer",
            jwtService.getExpiration(),
            userResponse
    );
}

@Transactional
public String resendVerificationOtp(String email) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalArgumentException("User not found.")
            );

    if (user.isEmailVerified()) {
        throw new IllegalArgumentException(
                "Email is already verified."
        );
    }

    otpService.resendOtp(
            email,
            OtpPurpose.EMAIL_VERIFICATION
    );

    return "A new verification OTP has been sent to your email.";
}

}
