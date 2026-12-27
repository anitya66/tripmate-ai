package com.tripmateai.modules.auth.repository;

import com.tripmateai.modules.auth.entity.EmailOtp;
import com.tripmateai.modules.auth.entity.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailOtpRepository
        extends JpaRepository<EmailOtp, Long> {

    Optional<EmailOtp> findTopByEmailAndPurposeAndUsedFalseOrderByCreatedAtDesc(
            String email,
            OtpPurpose purpose
    );

    void deleteByEmailAndPurpose(
            String email,
            OtpPurpose purpose
    );

    Optional<EmailOtp> findTopByEmailAndPurposeOrderByCreatedAtDesc(
        String email,
        OtpPurpose purpose
);
}