package com.studentos.auth;

/**
 * Abstraction for OTP delivery (email or SMS).
 * Implementations may use SMTP, Twilio, MSG91, Fast2SMS, etc.
 */
public interface OtpProvider {

    /**
     * Deliver the OTP to the destination (email address or phone number).
     * Returns the OTP only when the provider is a development/local provider,
     * otherwise returns {@code null}.
     */
    String send(String destination, String otp, OtpChannel channel);
}