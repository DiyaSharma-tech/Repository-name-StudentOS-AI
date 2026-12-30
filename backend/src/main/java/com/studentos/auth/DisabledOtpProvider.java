package com.studentos.auth;

import com.studentos.common.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Fail-closed OTP provider used unless a delivery provider is explicitly configured.
 * It prevents development OTPs from being logged or returned by default deployments.
 */
@Component
@ConditionalOnProperty(name = "otp.provider", havingValue = "disabled", matchIfMissing = true)
public class DisabledOtpProvider implements OtpProvider {

    @Override
    public String send(String destination, String otp, OtpChannel channel) {
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "OTP delivery is not configured. Contact the administrator.");
    }
}
