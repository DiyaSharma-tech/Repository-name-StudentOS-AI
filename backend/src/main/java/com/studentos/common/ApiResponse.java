package com.studentos.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, T data, String message, Integer status,
                             Instant timestamp, String error, String path) {

    public ApiResponse(boolean success, T data, String message, Integer status) {
        this(success, data, message, status, success ? null : Instant.now(), null, null);
    }

    public static <T> ApiResponse<T> success(T data, String message) {
        return new ApiResponse<>(true, data, message, null);
    }

    public static <T> ApiResponse<T> success(T data) {
        return success(data, null);
    }

    public static ApiResponse<Void> successMessage(String message) {
        return success(null, message);
    }

    public static ApiResponse<Void> error(String message, Integer status) {
        return error(message, status, status == null ? null : statusName(status), currentPath());
    }

    public static ApiResponse<Void> error(String message, Integer status, String error, String path) {
        return new ApiResponse<>(false, null, message, status, Instant.now(), error, path);
    }

    private static String statusName(int status) {
        try {
            return org.springframework.http.HttpStatus.valueOf(status).name();
        } catch (IllegalArgumentException ex) {
            return "ERROR";
        }
    }

    private static String currentPath() {
        var attributes = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (attributes instanceof org.springframework.web.context.request.ServletRequestAttributes servlet) {
            return servlet.getRequest().getRequestURI();
        }
        return null;
    }
}
