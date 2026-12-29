package com.tripmateai.modules.auth.service;

import com.tripmateai.common.exception.ResourceNotFoundException;

import com.tripmateai.modules.auth.dto.AuthResponse;
import com.tripmateai.modules.auth.dto.ForgotPasswordRequest;
import com.tripmateai.modules.auth.dto.LoginRequest;
import com.tripmateai.modules.auth.dto.RefreshTokenRequest;
import com.tripmateai.modules.auth.dto.RefreshTokenRotation;
import com.tripmateai.modules.auth.dto.RegisterRequest;
import com.tripmateai.modules.auth.dto.RegistrationResponse;
import com.tripmateai.modules.auth.dto.ResendOtpRequest;
import com.tripmateai.modules.auth.dto.ResetPasswordRequest;
import com.tripmateai.modules.auth.dto.SessionResponse;
import com.tripmateai.modules.auth.dto.VerifyEmailRequest;
import com.tripmateai.modules.auth.dto.VerifyResetOtpRequest;

import com.tripmateai.modules.auth.entity.OtpPurpose;
import com.tripmateai.modules.auth.entity.PasswordResetToken;

import com.tripmateai.modules.auth.repository.PasswordResetTokenRepository;
import com.tripmateai.modules.auth.security.JwtService;

import com.tripmateai.modules.user.dto.UserResponse;
import com.tripmateai.modules.user.entity.User;
import com.tripmateai.modules.user.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final OtpService otpService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final RefreshTokenService refreshTokenService;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Value("${app.password-reset.token-expiration-minutes}")
    private long resetTokenExpirationMinutes;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            OtpService otpService,
            PasswordResetTokenRepository passwordResetTokenRepository,
            RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.otpService = otpService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.refreshTokenService = refreshTokenService;
    }

    // REGISTER USER AND SEND EMAIL VERIFICATION OTP
    @Transactional
    public RegistrationResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException(
                    "Email is already registered."
            );
        }

        User user = new User();

        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setEmail(request.email());
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );
        user.setEmailVerified(false);

        User savedUser = userRepository.save(user);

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

    // LOGIN USER AND GENERATE ACCESS + REFRESH TOKENS
    @Transactional
    public AuthResponse login(
            LoginRequest request,
            String deviceInfo,
            String ipAddress
    ) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid credentials.")
                );

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities("ROLE_USER")
                .build();

        String accessToken = jwtService.generateToken(userDetails);

        String refreshToken = refreshTokenService.createRefreshToken(
                user.getId(),
                deviceInfo,
                ipAddress
        );

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getExpiration(),
                toUserResponse(user)
        );
    }

    // VERIFY EMAIL OTP AND GENERATE ACCESS + REFRESH TOKENS
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public AuthResponse verifyEmail(
            VerifyEmailRequest request,
            String deviceInfo,
            String ipAddress
    ) {

        otpService.verifyOtp(
                request.email(),
                request.otp(),
                OtpPurpose.EMAIL_VERIFICATION
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found.")
                );

        if (user.isEmailVerified()) {
            throw new IllegalArgumentException(
                    "Email is already verified."
            );
        }

        user.setEmailVerified(true);
        userRepository.save(user);

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities("ROLE_USER")
                .build();

        String accessToken = jwtService.generateToken(userDetails);

        String refreshToken = refreshTokenService.createRefreshToken(
                user.getId(),
                deviceInfo,
                ipAddress
        );

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getExpiration(),
                toUserResponse(user)
        );
    }

    // RESEND EMAIL VERIFICATION OTP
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

    // FORGOT PASSWORD - SEND OTP
    @Transactional
    public String forgotPassword(ForgotPasswordRequest request) {

        userRepository.findByEmail(request.email())
                .filter(User::isEmailVerified)
                .ifPresent(user ->
                        otpService.generateAndSendOtp(
                                user.getEmail(),
                                OtpPurpose.PASSWORD_RESET
                        )
                );

        return "If a verified account exists for this email, a password reset OTP has been sent.";
    }

    // VERIFY PASSWORD RESET OTP
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public String verifyResetOtp(VerifyResetOtpRequest request) {

        User user = userRepository.findByEmail(request.email())
                .filter(User::isEmailVerified)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid or expired OTP."
                        )
                );

        otpService.verifyOtp(
                user.getEmail(),
                request.otp(),
                OtpPurpose.PASSWORD_RESET
        );

        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashResetToken(rawToken);

        passwordResetTokenRepository.deleteByEmail(user.getEmail());

        PasswordResetToken resetToken = new PasswordResetToken();

        resetToken.setEmail(user.getEmail());
        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiresAt(
                LocalDateTime.now().plusMinutes(
                        resetTokenExpirationMinutes
                )
        );
        resetToken.setUsed(false);

        passwordResetTokenRepository.save(resetToken);

        return rawToken;
    }

    // RESET PASSWORD
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public String resetPassword(ResetPasswordRequest request) {

        String tokenHash = hashResetToken(request.resetToken());

        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenHashAndUsedFalse(tokenHash)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid or expired reset token."
                        )
                );

        if (!LocalDateTime.now().isBefore(resetToken.getExpiresAt())) {

            resetToken.setUsed(true);
            passwordResetTokenRepository.save(resetToken);

            throw new IllegalArgumentException(
                    "Reset token has expired. Please start again."
            );
        }

        User user = userRepository.findByEmail(resetToken.getEmail())
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found.")
                );

        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword())
        );

        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        // Revoke all refresh sessions after password reset.
        refreshTokenService.revokeAllUserSessions(user.getId());

        return "Password has been reset successfully.";
    }

    // REFRESH ACCESS TOKEN AND ROTATE REFRESH TOKEN
    @Transactional
    public AuthResponse refreshAccessToken(RefreshTokenRequest request) {

        RefreshTokenRotation rotation =
                refreshTokenService.rotateRefreshToken(
                        request.refreshToken()
                );

        User user = userRepository.findById(rotation.userId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found.")
                );

        if (!user.isEmailVerified()) {
            throw new IllegalArgumentException("Email is not verified.");
        }

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities("ROLE_USER")
                .build();

        String newAccessToken = jwtService.generateToken(userDetails);

        return new AuthResponse(
                newAccessToken,
                rotation.refreshToken(),
                "Bearer",
                jwtService.getExpiration(),
                toUserResponse(user)
        );
    }

    // LOGOUT CURRENT SESSION
    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revokeRefreshToken(refreshToken);
    }

    // GET ALL ACTIVE SESSIONS
    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessions(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found.")
                );

        return refreshTokenService.getActiveSessions(user.getId());
    }

    // REVOKE ONE SESSION
    @Transactional
    public void revokeSession(String email, Long sessionId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found.")
                );

        refreshTokenService.revokeSession(
                user.getId(),
                sessionId
        );
    }

    // LOGOUT FROM ALL DEVICES
    @Transactional
    public void logoutAllDevices(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found.")
                );

        refreshTokenService.revokeAllUserSessions(user.getId());
    }

    // SHA-256 HASH FOR RESET TOKEN LOOKUP
    private String hashResetToken(String token) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to process reset token.",
                    exception
            );
        }
    }

    // CONVERT USER ENTITY TO RESPONSE DTO
    private UserResponse toUserResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}