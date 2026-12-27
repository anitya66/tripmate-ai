package com.tripmateai.modules.auth.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public void sendOtpEmail(String recipientEmail, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail);
            helper.setTo(recipientEmail);
            helper.setSubject("TripMate AI - Email Verification OTP");

            String htmlContent = """
                    <div style="font-family: Arial, sans-serif;
                                max-width: 500px; margin: auto;
                                padding: 25px; color: #333;">

                        <h2 style="color: #2563eb;">
                            Welcome to TripMate AI!
                        </h2>

                        <p>
                            Thank you for registering with TripMate AI.
                            Use the verification code below to verify
                            your email address.
                        </p>

                        <div style="background: #eff6ff;
                                    padding: 20px;
                                    text-align: center;
                                    border-radius: 8px;
                                    margin: 25px 0;">

                            <h1 style="letter-spacing: 10px;
                                       color: #2563eb;
                                       margin: 0;">
                                %s
                            </h1>
                        </div>

                        <p>
                            This OTP is valid for <strong>5 minutes</strong>.
                        </p>

                        <p>
                            Do not share this code with anyone.
                            If you did not request this code,
                            you can safely ignore this email.
                        </p>

                        <br/>

                        <strong>Team TripMate AI</strong>
                    </div>
                    """.formatted(otp);

            helper.setText(htmlContent, true);

            mailSender.send(message);

        } catch (MessagingException | MailException exception) {
            throw new RuntimeException(
                    "Unable to send verification email.",
                    exception
            );
        }
    }
}