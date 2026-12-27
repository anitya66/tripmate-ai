
package com.tripmateai.modules.auth.service;

import com.tripmateai.modules.auth.entity.EmailOtp;
import com.tripmateai.modules.auth.entity.OtpPurpose;
import com.tripmateai.modules.auth.repository.EmailOtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final EmailOtpRepository emailOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.otp.expiration-minutes}")
    private long expirationMinutes;

    @Value("${app.otp.max-attempts}")
    private int maxAttempts;

    @Value("${app.otp.resend-cooldown-seconds}")
    private long resendCooldownSeconds;

    // Generate and send OTP
    @Transactional
    public void generateAndSendOtp(String email, OtpPurpose purpose) {

        // Invalidate previous unused OTPs.
        emailOtpRepository.deleteByEmailAndPurpose(email, purpose);

        String otp = String.format(
                "%06d",
                SECURE_RANDOM.nextInt(1_000_000)
        );

        EmailOtp emailOtp = new EmailOtp();
        emailOtp.setEmail(email);
        emailOtp.setOtpHash(passwordEncoder.encode(otp));
        emailOtp.setPurpose(purpose);
        emailOtp.setExpiresAt(
                LocalDateTime.now().plusMinutes(expirationMinutes)
        );
        emailOtp.setAttempts(0);
        emailOtp.setUsed(false);

        emailOtpRepository.save(emailOtp);

        emailService.sendOtpEmail(email, otp, purpose);
    }

    // Verify OTP
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void verifyOtp(String email, String otp, OtpPurpose purpose) {

        EmailOtp emailOtp = emailOtpRepository
                .findTopByEmailAndPurposeAndUsedFalseOrderByCreatedAtDesc(
                        email,
                        purpose
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No active OTP found. Please request a new OTP."
                        )
                );

        // Check expiration.
        if (LocalDateTime.now().isAfter(emailOtp.getExpiresAt())) {
            emailOtp.setUsed(true);
            emailOtpRepository.save(emailOtp);

            throw new IllegalArgumentException(
                    "OTP has expired. Please request a new OTP."
            );
        }

        // Check maximum attempts.
        if (emailOtp.getAttempts() >= maxAttempts) {
            emailOtp.setUsed(true);
            emailOtpRepository.save(emailOtp);

            throw new IllegalArgumentException(
                    "Maximum OTP attempts exceeded. Please request a new OTP."
            );
        }

        // Compare submitted OTP with stored BCrypt hash.
        if (!passwordEncoder.matches(otp, emailOtp.getOtpHash())) {

            emailOtp.setAttempts(emailOtp.getAttempts() + 1);

            if (emailOtp.getAttempts() >= maxAttempts) {
                emailOtp.setUsed(true);
            }

            emailOtpRepository.save(emailOtp);

            throw new IllegalArgumentException(
                    emailOtp.isUsed()
                            ? "Maximum OTP attempts exceeded. Please request a new OTP."
                            : "Invalid OTP. Please try again."
            );
        }

        // OTP is correct. Mark it as used.
        emailOtp.setUsed(true);
        emailOtpRepository.save(emailOtp);
    }

    @Transactional
public void resendOtp(String email, OtpPurpose purpose) {

    LocalDateTime now = LocalDateTime.now();

    var latestOtp = emailOtpRepository
            .findTopByEmailAndPurposeOrderByCreatedAtDesc(
                    email,
                    purpose
            );

    if (latestOtp.isPresent()) {

        LocalDateTime nextAllowedTime =
                latestOtp.get().getCreatedAt()
                        .plusSeconds(resendCooldownSeconds);

        if (now.isBefore(nextAllowedTime)) {
            long remainingSeconds =
                    java.time.Duration.between(now, nextAllowedTime)
                            .getSeconds() + 1;

            throw new IllegalArgumentException(
                    "Please wait " + remainingSeconds
                            + " seconds before requesting another OTP."
            );
        }
    }

    generateAndSendOtp(email, purpose);
}
}
