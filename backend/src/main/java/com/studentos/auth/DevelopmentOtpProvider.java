package com.studentos.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * DEVELOPMENT ONLY OTP provider.
 * Does not contact any external service: it logs the OTP to the server console and
 * returns it to the caller so the flow can be exercised locally.
 * Replace with a real provider (SMTP / Twilio / MSG91 / Fast2SMS) in production.
 */
@Component
@ConditionalOnProperty(name = "otp.provider", havingValue = "development")
public class DevelopmentOtpProvider implements OtpProvider {

    private static final Logger log = LoggerFactory.getLogger(DevelopmentOtpProvider.class);

    @Override
    public String send(String destination, String otp, OtpChannel channel) {
        log.info("[DEV-ONLY] {} OTP for {} = {} (do not use in production)", channel, destination, otp);
        return otp;
    }
}