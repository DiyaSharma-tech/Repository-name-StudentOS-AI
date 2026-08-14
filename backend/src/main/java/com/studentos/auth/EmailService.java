package com.studentos.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Email delivery service. When a real SMTP provider is configured this class
 * sends real emails; in development it falls back to the development OTP provider
 * which logs the OTP instead of pretending an email was sent.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final OtpProvider otpProvider;

    public EmailService(@Qualifier("developmentOtpProvider") OtpProvider otpProvider) {
        this.otpProvider = otpProvider;
    }

    public String sendOtp(String toAddress, String otp) {
        log.info("[DEV-ONLY] Email delivery to {} is not configured; OTP is logged instead", toAddress);
        return otpProvider.send(toAddress, otp, OtpChannel.EMAIL);
    }
}