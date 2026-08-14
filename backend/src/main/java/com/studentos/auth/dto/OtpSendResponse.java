package com.studentos.auth.dto;

public record OtpSendResponse(
        String message,
        String devOtp
) {}