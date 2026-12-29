package com.studentos.auth;

import com.studentos.auth.dto.*;
import com.studentos.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final OtpService otpService;
    private final EmailService emailService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final boolean passwordResetEnabled;

    private final long refreshExpirationDays;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       OtpService otpService,
                       EmailService emailService,
                       JwtService jwtService,
                       PasswordEncoder passwordEncoder,
                       @Value("${auth.password-reset.enabled:false}") boolean passwordResetEnabled,
                       @Value("${jwt.refresh-expiration-days:7}") long refreshExpirationDays) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.otpService = otpService;
        this.emailService = emailService;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetEnabled = passwordResetEnabled;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String phone = normalizePhone(request.phone());
        if (phone.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }

        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email address is already registered");
        }
        List<String> candidates = getPhoneCandidates(phone);
        String p1 = !candidates.isEmpty() ? candidates.get(0) : phone;
        String p2 = candidates.size() > 1 ? candidates.get(1) : phone;
        String p3 = candidates.size() > 2 ? candidates.get(2) : phone;
        String p4 = candidates.size() > 3 ? candidates.get(3) : phone;
        if (userRepository.findByPhoneCandidates(p1, p2, p3, p4).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Phone number is already registered");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(User.Role.STUDENT);
        user.setActive(true);
        user.setStatus(User.Status.ACTIVE);
        user = userRepository.save(user);

        return toUserResponse(user);
    }

    public record LoginResult(AuthResponse response, String refreshTokenValue) {
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        String idStr = request.resolveIdentifier();
        if (idStr.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email or phone number is required");
        }

        User user;
        if (idStr.contains("@")) {
            user = userRepository.findByEmail(idStr.toLowerCase().trim())
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        } else {
            List<String> candidates = getPhoneCandidates(idStr);
            String p1 = !candidates.isEmpty() ? candidates.get(0) : idStr;
            String p2 = candidates.size() > 1 ? candidates.get(1) : idStr;
            String p3 = candidates.size() > 2 ? candidates.get(2) : idStr;
            String p4 = candidates.size() > 3 ? candidates.get(3) : idStr;
            user = userRepository.findByPhoneCandidates(p1, p2, p3, p4)
                    .or(() -> userRepository.findByEmail(idStr.toLowerCase().trim()))
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        }

        if (!user.isActive() || user.getStatus() != User.Status.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been disabled or suspended");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        return issueTokens(user);
    }

    @Transactional
    public LoginResult loginWithPhoneOtp(String phone, String code) {
        Long userId = otpService.verifyLoginOtp(phone, code);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!user.isActive() || user.getStatus() != User.Status.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been disabled");
        }
        return issueTokens(user);
    }

    @Transactional
    public LoginResult loginWithEmailOtp(String email, String code) {
        Long userId = otpService.verifyEmailLoginOtp(email, code);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!user.isActive() || user.getStatus() != User.Status.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been disabled");
        }
        return issueTokens(user);
    }

    @Transactional
    public String forgotPassword(String identifier) {
        if (!passwordResetEnabled || identifier == null || identifier.isBlank()) {
            return "If the account exists, password reset instructions have been generated.";
        }
        String idStr = identifier.trim();
        Optional<User> userOpt;
        if (idStr.contains("@")) {
            userOpt = userRepository.findByEmail(idStr.toLowerCase());
        } else {
            userOpt = userRepository.findByPhone(normalizePhone(idStr));
        }

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String rawToken = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUser(user);
            resetToken.setTokenHash(JwtService.sha256Hex(rawToken));
            resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(15));
            passwordResetTokenRepository.save(resetToken);
            emailService.sendOtp(user.getEmail(), rawToken);
            return "If the account exists, password reset instructions have been generated.";
        }

        return "If the account exists, password reset instructions have been generated.";
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank() || newPassword == null || newPassword.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Token and new password are required");
        }

        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(JwtService.sha256Hex(rawToken.trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired password reset token"));

        if (token.getUsedAt() != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reset token has already been used");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reset token has expired");
        }

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
        userRepository.save(user);

        token.setUsedAt(LocalDateTime.now());
        passwordResetTokenRepository.save(token);

        revokeAllUserSessions(user.getId());
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
        userRepository.save(user);

        revokeAllUserSessions(userId);
    }

    @Transactional(readOnly = true)
    public List<SessionView> getActiveSessions(Long userId, String currentRawRefreshToken) {
        String currentHash = currentRawRefreshToken != null && !currentRawRefreshToken.isBlank()
                ? JwtService.sha256Hex(currentRawRefreshToken) : "";

        return refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId).stream()
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()))
                .map(t -> new SessionView(
                        t.getId(),
                        t.getCreatedAt(),
                        t.getExpiresAt(),
                        t.getTokenHash().equals(currentHash)
                )).toList();
    }

    @Transactional
    public void revokeAllSessions(Long userId) {
        revokeAllUserSessions(userId);
    }

    @Transactional
    public void deactivateAccount(Long userId, String password, String reason) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password verification failed");
        }

        user.setActive(false);
        user.setStatus(User.Status.DEACTIVATED);
        user.setStatusReason(reason != null && !reason.isBlank() ? reason.trim() : "Self-deactivated by user");
        user.setStatusChangedAt(LocalDateTime.now());
        user.setStatusChangedBy(userId);
        userRepository.save(user);

        revokeAllUserSessions(userId);
    }

    @Transactional
    public LoginResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token missing");
        }

        RefreshToken token = refreshTokenRepository.findByTokenHash(JwtService.sha256Hex(rawRefreshToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (token.getRevokedAt() != null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has been revoked");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has expired");
        }

        User user = token.getUser();
        if (!user.isActive() || user.getStatus() != User.Status.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been disabled");
        }

        token.setRevokedAt(LocalDateTime.now());
        refreshTokenRepository.save(token);

        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(JwtService.sha256Hex(rawRefreshToken))
                .ifPresent(token -> {
                    token.setRevokedAt(LocalDateTime.now());
                    refreshTokenRepository.save(token);
                });
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return toUserResponse(user);
    }

    public String getRefreshCookieName() {
        return "refresh_token";
    }

    private void revokeAllUserSessions(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId)
                .forEach(token -> {
                    token.setRevokedAt(now);
                    refreshTokenRepository.save(token);
                });
    }

    private LoginResult issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);

        String refreshValue = jwtService.generateRefreshTokenValue();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(JwtService.sha256Hex(refreshValue));
        refreshToken.setExpiresAt(LocalDateTime.now().plusDays(refreshExpirationDays));
        refreshTokenRepository.save(refreshToken);

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        return new LoginResult(
                new AuthResponse(
                        accessToken,
                        "Bearer",
                        jwtService.getExpirationMs() / 1000,
                        toUserResponse(user)
                ),
                refreshValue
        );
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                user.isEmailVerified(),
                user.isPhoneVerified()
        );
    }

    public static String normalizePhone(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^0-9+]", "").trim();
        String digitsOnly = raw.replaceAll("\\D", "").trim();
        if (digitsOnly.length() == 10) {
            return "+91" + digitsOnly;
        }
        if (digitsOnly.length() == 12 && digitsOnly.startsWith("91")) {
            return "+" + digitsOnly;
        }
        return cleaned.startsWith("+") ? cleaned : (digitsOnly.isEmpty() ? "" : "+" + digitsOnly);
    }

    public static List<String> getPhoneCandidates(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        String cleaned = raw.replaceAll("[^0-9+]", "").trim();
        String digitsOnly = raw.replaceAll("\\D", "").trim();
        if (digitsOnly.startsWith("91") && digitsOnly.length() == 12) {
            digitsOnly = digitsOnly.substring(2);
        } else if (digitsOnly.startsWith("0") && digitsOnly.length() == 11) {
            digitsOnly = digitsOnly.substring(1);
        }
        String withPlus91 = "+91" + digitsOnly;
        String withZero = "0" + digitsOnly;
        String rawTrimmed = raw.trim();
        Set<String> set = new LinkedHashSet<>();
        if (!withPlus91.equals("+91")) set.add(withPlus91);
        if (!digitsOnly.isEmpty()) set.add(digitsOnly);
        if (!cleaned.isEmpty()) set.add(cleaned);
        if (!rawTrimmed.isEmpty()) set.add(rawTrimmed);
        if (!withZero.equals("0")) set.add(withZero);
        return new ArrayList<>(set);
    }
}
