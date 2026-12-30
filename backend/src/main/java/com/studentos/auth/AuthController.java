package com.studentos.auth;

import com.studentos.auth.dto.*;
import com.studentos.common.ApiResponse;
import com.studentos.common.ApiException;
import com.studentos.security.UserPrincipal;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final OtpService otpService;
    private final boolean secureCookie;
    private final String sameSite;
    private final int refreshCookieMaxAge;
    private final List<String> allowedOrigins;

    public AuthController(AuthService authService, OtpService otpService,
                          @Value("${auth.cookie.secure:false}") boolean secureCookie,
                          @Value("${auth.cookie.same-site:Lax}") String sameSite,
                          @Value("${jwt.refresh-expiration-days:7}") int refreshExpirationDays,
                          @Value("${app.cors.allowed-origins}") String allowedOrigins) {
        this.authService = authService;
        this.otpService = otpService;
        this.secureCookie = secureCookie;
        this.sameSite = sameSite;
        this.refreshCookieMaxAge = Math.multiplyExact(refreshExpirationDays, 24 * 3600);
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(value -> !value.isBlank()).toList();
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(authService.register(request), "Registration successful"));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,
                                                           HttpServletResponse response) {
        AuthService.LoginResult result = authService.login(request);
        setRefreshCookie(response, result.refreshTokenValue());
        return ResponseEntity.ok(ApiResponse.success(result.response(), "Login successful"));
    }

    @PostMapping("/email/send-otp")
    public ResponseEntity<ApiResponse<OtpSendResponse>> sendEmailOtp(@Valid @RequestBody SendOtpRequest request) {
        return ResponseEntity.ok(ApiResponse.success(otpService.sendEmailOtp(request.identifier()), "OTP sent"));
    }

    @PostMapping("/email/verify-otp")
    public ResponseEntity<ApiResponse<Void>> verifyEmailOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(ApiResponse.successMessage(otpService.verifyEmailOtp(request.identifier(), request.code())));
    }

    @PostMapping("/phone/send-otp")
    public ResponseEntity<ApiResponse<OtpSendResponse>> sendPhoneOtp(@Valid @RequestBody SendOtpRequest request) {
        return ResponseEntity.ok(ApiResponse.success(otpService.sendPhoneOtp(request.identifier()), "OTP sent"));
    }

    @PostMapping("/phone/verify-otp")
    public ResponseEntity<ApiResponse<Void>> verifyPhoneOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(ApiResponse.successMessage(otpService.verifyPhoneOtp(request.identifier(), request.code())));
    }

    @PostMapping("/phone/send-login-otp")
    public ResponseEntity<ApiResponse<OtpSendResponse>> sendLoginOtp(@Valid @RequestBody SendOtpRequest request) {
        return ResponseEntity.ok(ApiResponse.success(otpService.sendLoginOtp(request.identifier()), "OTP sent"));
    }

    @PostMapping("/phone/verify-login-otp")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyLoginOtp(@Valid @RequestBody VerifyOtpRequest request,
                                                                    HttpServletResponse response) {
        AuthService.LoginResult result = authService.loginWithPhoneOtp(request.identifier(), request.code());
        setRefreshCookie(response, result.refreshTokenValue());
        return ResponseEntity.ok(ApiResponse.success(result.response(), "Login successful"));
    }

    @PostMapping("/email/send-login-otp")
    public ResponseEntity<ApiResponse<OtpSendResponse>> sendEmailLoginOtp(@Valid @RequestBody SendOtpRequest request) {
        return ResponseEntity.ok(ApiResponse.success(otpService.sendEmailLoginOtp(request.identifier()), "OTP sent"));
    }

    @PostMapping("/email/verify-login-otp")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyEmailLoginOtp(@Valid @RequestBody VerifyOtpRequest request,
                                                                         HttpServletResponse response) {
        AuthService.LoginResult result = authService.loginWithEmailOtp(request.identifier(), request.code());
        setRefreshCookie(response, result.refreshTokenValue());
        return ResponseEntity.ok(ApiResponse.success(result.response(), "Login successful"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(HttpServletRequest request,
                                                             HttpServletResponse response) {
        requireTrustedOrigin(request);
        String refreshValue = findCookie(request, authService.getRefreshCookieName());
        AuthService.LoginResult result = authService.refresh(refreshValue);
        setRefreshCookie(response, result.refreshTokenValue());
        return ResponseEntity.ok(ApiResponse.success(result.response(), "Token refreshed"));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request, HttpServletResponse response) {
        requireTrustedOrigin(request);
        String refreshValue = findCookie(request, authService.getRefreshCookieName());
        authService.logout(refreshValue);
        clearCookie(response, authService.getRefreshCookieName());
        return ResponseEntity.ok(ApiResponse.successMessage("Logged out successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<String>> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        String tokenOrMsg = authService.forgotPassword(request.resolveIdentifier());
        return ResponseEntity.ok(ApiResponse.success(tokenOrMsg, "Password reset instructions processed"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.ok(ApiResponse.successMessage("Password has been reset successfully. Please log in with your new password."));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@AuthenticationPrincipal UserPrincipal principal,
                                                           @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(principal.id(), request.currentPassword(), request.newPassword());
        return ResponseEntity.ok(ApiResponse.successMessage("Password changed successfully. All other sessions have been logged out."));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<java.util.List<SessionView>>> getSessions(@AuthenticationPrincipal UserPrincipal principal,
                                                                               HttpServletRequest request) {
        String refreshValue = findCookie(request, authService.getRefreshCookieName());
        return ResponseEntity.ok(ApiResponse.success(authService.getActiveSessions(principal.id(), refreshValue)));
    }

    @PostMapping("/sessions/revoke-all")
    public ResponseEntity<ApiResponse<Void>> revokeAllSessions(@AuthenticationPrincipal UserPrincipal principal,
                                                               HttpServletResponse response) {
        authService.revokeAllSessions(principal.id());
        clearCookie(response, authService.getRefreshCookieName());
        return ResponseEntity.ok(ApiResponse.successMessage("All active sessions revoked."));
    }

    @PostMapping("/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivateAccount(@AuthenticationPrincipal UserPrincipal principal,
                                                              @Valid @RequestBody DeactivateAccountRequest request,
                                                              HttpServletResponse response) {
        authService.deactivateAccount(principal.id(), request.password(), request.reason());
        clearCookie(response, authService.getRefreshCookieName());
        return ResponseEntity.ok(ApiResponse.successMessage("Your account has been deactivated."));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(authService.getCurrentUser(principal.id())));
    }

    private void requireTrustedOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        // Non-browser clients may omit Origin; browsers include it on these POST requests.
        if (origin != null && !allowedOrigins.contains(origin.trim())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Untrusted request origin.");
        }
    }

    private String findCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (name.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    private void setRefreshCookie(HttpServletResponse response, String refreshValue) {
        Cookie cookie = new Cookie(authService.getRefreshCookieName(), refreshValue);
        cookie.setHttpOnly(true);
        cookie.setSecure(secureCookie);
        cookie.setPath("/api/auth");
        cookie.setMaxAge(refreshCookieMaxAge);
        cookie.setAttribute("SameSite", sameSite);
        response.addCookie(cookie);
    }

    private void clearCookie(HttpServletResponse response, String name) {
        Cookie cookie = new Cookie(name, "");
        cookie.setHttpOnly(true);
        cookie.setSecure(secureCookie);
        cookie.setPath("/api/auth");
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", sameSite);
        response.addCookie(cookie);
    }
}
