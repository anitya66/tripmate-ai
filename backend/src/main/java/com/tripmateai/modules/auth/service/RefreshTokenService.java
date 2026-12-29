package com.tripmateai.modules.auth.service;

import com.tripmateai.common.exception.ResourceNotFoundException;
import com.tripmateai.modules.auth.dto.RefreshTokenRotation;
import com.tripmateai.modules.auth.dto.SessionResponse;
import com.tripmateai.modules.auth.entity.RefreshToken;
import com.tripmateai.modules.auth.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.refresh-token.expiration-days}")
    private long expirationDays;

    // Create a refresh token and store only its hash.
    @Transactional
    public String createRefreshToken(
            Long userId,
            String deviceInfo,
            String ipAddress
    ) {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setUserId(userId);
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setExpiresAt(
                LocalDateTime.now().plusDays(expirationDays)
        );
        refreshToken.setRevoked(false);
        refreshToken.setDeviceInfo(deviceInfo);
        refreshToken.setIpAddress(ipAddress);

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    // Validate a refresh token.
    @Transactional(readOnly = true)
    public RefreshToken validateRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Refresh token is required.");
        }

        RefreshToken refreshToken = refreshTokenRepository
                .findByTokenHashAndRevokedFalse(hashToken(rawToken))
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid refresh token.")
                );

        if (!LocalDateTime.now().isBefore(refreshToken.getExpiresAt())) {
            throw new IllegalArgumentException(
                    "Refresh token has expired. Please login again."
            );
        }

        return refreshToken;
    }

    // Revoke one refresh token (logout).
    @Transactional
    public void revokeRefreshToken(String rawToken) {

        RefreshToken refreshToken = validateRefreshToken(rawToken);

        refreshToken.setRevoked(true);
        refreshToken.setLastUsedAt(LocalDateTime.now());

        refreshTokenRepository.save(refreshToken);
    }

    // Rotate the old refresh token and issue a new one.
    @Transactional
    public RefreshTokenRotation rotateRefreshToken(String rawToken) {

        RefreshToken oldToken = validateRefreshToken(rawToken);

        Long userId = oldToken.getUserId();
        String deviceInfo = oldToken.getDeviceInfo();
        String ipAddress = oldToken.getIpAddress();

        oldToken.setRevoked(true);
        oldToken.setLastUsedAt(LocalDateTime.now());

        refreshTokenRepository.save(oldToken);

        String newRefreshToken = createRefreshToken(
                userId,
                deviceInfo,
                ipAddress
        );

        return new RefreshTokenRotation(
                userId,
                newRefreshToken,
                deviceInfo,
                ipAddress
        );
    }

    // Get all non-expired active sessions for a user.
    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessions(Long userId) {

        LocalDateTime now = LocalDateTime.now();

        return refreshTokenRepository
                .findByUserIdAndRevokedFalse(userId)
                .stream()
                .filter(token -> token.getExpiresAt().isAfter(now))
                .map(token -> new SessionResponse(
                        token.getId(),
                        token.getDeviceInfo(),
                        token.getIpAddress(),
                        token.getCreatedAt(),
                        token.getLastUsedAt(),
                        token.getExpiresAt()
                ))
                .toList();
    }

    // Revoke one session belonging to the specified user.
    @Transactional
    public void revokeSession(Long userId, Long sessionId) {

        RefreshToken session = refreshTokenRepository
                .findByIdAndUserId(sessionId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Session not found.")
                );

        if (!session.isRevoked()) {
            session.setRevoked(true);
            session.setLastUsedAt(LocalDateTime.now());

            refreshTokenRepository.save(session);
        }
    }

    // Revoke all active sessions for a user.
    @Transactional
    public void revokeAllUserSessions(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    // SHA-256 hash for refresh token lookup.
    private String hashToken(String token) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Unable to hash refresh token.",
                    exception
            );
        }
    }
}