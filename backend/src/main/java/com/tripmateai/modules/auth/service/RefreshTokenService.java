
package com.tripmateai.modules.auth.service;

import com.tripmateai.modules.auth.dto.RefreshTokenRotation;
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

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.refresh-token.expiration-days}")
    private long expirationDays;

    // CREATE AND STORE A REFRESH TOKEN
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

        // Return raw token only to the client.
        return rawToken;
    }

    // VALIDATE REFRESH TOKEN
    @Transactional(readOnly = true)
    public RefreshToken validateRefreshToken(String rawToken) {

        String tokenHash = hashToken(rawToken);

        RefreshToken refreshToken =
                refreshTokenRepository
                        .findByTokenHashAndRevokedFalse(tokenHash)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Invalid refresh token."
                                )
                        );

        if (!LocalDateTime.now().isBefore(refreshToken.getExpiresAt())) {
            throw new IllegalArgumentException(
                    "Refresh token has expired. Please login again."
            );
        }

        return refreshToken;
    }

    // REVOKE REFRESH TOKEN
    @Transactional
    public void revokeRefreshToken(String rawToken) {

        RefreshToken refreshToken = validateRefreshToken(rawToken);

        refreshToken.setRevoked(true);
        refreshToken.setLastUsedAt(LocalDateTime.now());

        refreshTokenRepository.save(refreshToken);
    }

    // REVOKE ALL USER SESSIONS
    @Transactional
    public void revokeAllUserSessions(Long userId) {

        refreshTokenRepository.revokeAllByUserId(userId);
    }

    // SHA-256 TOKEN HASH
    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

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

    @Transactional
public RefreshTokenRotation rotateRefreshToken(String rawToken) {

    String tokenHash = hashToken(rawToken);

    RefreshToken oldToken = refreshTokenRepository
            .findByTokenHashAndRevokedFalse(tokenHash)
            .orElseThrow(() ->
                    new IllegalArgumentException("Invalid refresh token")
            );

    if (oldToken.getExpiresAt().isBefore(LocalDateTime.now())) {
    throw new IllegalArgumentException("Refresh token has expired");
}

    // Capture session details before revoking the old token.
    Long userId = oldToken.getUserId();
    String deviceInfo = oldToken.getDeviceInfo();
    String ipAddress = oldToken.getIpAddress();

    // Revoke old token.
    oldToken.setRevoked(true);
    oldToken.setLastUsedAt(LocalDateTime.now());
    refreshTokenRepository.save(oldToken);

    // Generate and store a new refresh token.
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
}
