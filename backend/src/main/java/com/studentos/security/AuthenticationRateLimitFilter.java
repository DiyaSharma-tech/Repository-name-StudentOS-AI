package com.studentos.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.common.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class AuthenticationRateLimitFilter extends OncePerRequestFilter {

    private static final Map<String, LimitType> LIMITED_PATHS = Map.ofEntries(
            Map.entry("/api/auth/login", LimitType.LOGIN),
            Map.entry("/api/auth/register", LimitType.REGISTRATION),
            Map.entry("/api/auth/forgot-password", LimitType.PASSWORD_RESET),
            Map.entry("/api/auth/reset-password", LimitType.PASSWORD_RESET),
            Map.entry("/api/auth/email/send-otp", LimitType.OTP),
            Map.entry("/api/auth/phone/send-otp", LimitType.OTP),
            Map.entry("/api/auth/email/send-login-otp", LimitType.OTP),
            Map.entry("/api/auth/phone/send-login-otp", LimitType.OTP),
            Map.entry("/api/auth/email/verify-otp", LimitType.OTP),
            Map.entry("/api/auth/phone/verify-otp", LimitType.OTP),
            Map.entry("/api/auth/email/verify-login-otp", LimitType.OTP),
            Map.entry("/api/auth/phone/verify-login-otp", LimitType.OTP));

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final long windowMillis;
    private final int loginMax;
    private final int registrationMax;
    private final int otpMax;
    private final int passwordResetMax;

    public AuthenticationRateLimitFilter(ObjectMapper objectMapper,
            @Value("${app.rate-limit.auth.window-seconds:60}") long windowSeconds,
            @Value("${app.rate-limit.auth.login-max:10}") int loginMax,
            @Value("${app.rate-limit.auth.registration-max:5}") int registrationMax,
            @Value("${app.rate-limit.auth.otp-max:10}") int otpMax,
            @Value("${app.rate-limit.auth.password-reset-max:5}") int passwordResetMax) {
        this.objectMapper = objectMapper;
        this.windowMillis = Math.max(1, windowSeconds) * 1000;
        this.loginMax = Math.max(1, loginMax);
        this.registrationMax = Math.max(1, registrationMax);
        this.otpMax = Math.max(1, otpMax);
        this.passwordResetMax = Math.max(1, passwordResetMax);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !LIMITED_PATHS.containsKey(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long now = System.currentTimeMillis();
        LimitType type = LIMITED_PATHS.get(request.getRequestURI());
        String key = type + ":" + clientAddress(request);
        Window window = windows.compute(key, (ignored, current) ->
                current == null || now - current.startedAt >= windowMillis ? new Window(now) : current);
        int attempts = window.count.incrementAndGet();
        int limit = switch (type) {
            case LOGIN -> loginMax;
            case REGISTRATION -> registrationMax;
            case OTP -> otpMax;
            case PASSWORD_RESET -> passwordResetMax;
        };
        if (attempts > limit) {
            long retryAfter = Math.max(1, (windowMillis - (now - window.startedAt) + 999) / 1000);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getWriter(), ApiResponse.error(
                    "Too many authentication attempts. Try again later.", 429,
                    "TOO_MANY_REQUESTS", request.getRequestURI()));
            return;
        }
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(entry -> now - entry.getValue().startedAt >= windowMillis);
        }
        chain.doFilter(request, response);
    }

    private String clientAddress(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    private enum LimitType { LOGIN, REGISTRATION, OTP, PASSWORD_RESET }

    private static final class Window {
        private final long startedAt;
        private final AtomicInteger count = new AtomicInteger();
        private Window(long startedAt) { this.startedAt = startedAt; }
    }
}
