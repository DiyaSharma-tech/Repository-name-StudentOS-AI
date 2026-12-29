package com.studentos.auth;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class DisabledOtpProviderTest {

    @Test
    void refusesToSendOtpWhenDeliveryIsNotConfigured() {
        DisabledOtpProvider provider = new DisabledOtpProvider();

        assertThrows(ApiException.class,
                () -> provider.send("student@example.com", "123456", OtpChannel.EMAIL));
    }
}
