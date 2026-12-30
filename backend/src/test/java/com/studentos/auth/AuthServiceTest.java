package com.studentos.auth;

import com.studentos.auth.dto.*;
import com.studentos.common.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private OtpService otpService;
    @Mock private EmailService emailService;
    @Mock private JwtService jwtService;
    @Mock private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository, refreshTokenRepository, passwordResetTokenRepository,
                otpService, emailService, jwtService, passwordEncoder, true, 7
        );
    }

    @Test
    void testRegistrationSuccess() {
        RegisterRequest req = new RegisterRequest("Test Student", "student@test.com", "9876543210", "password123");
        when(userRepository.existsByEmail("student@test.com")).thenReturn(false);
        when(userRepository.findByPhoneCandidates(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashed_pwd");

        User savedUser = new User();
        savedUser.setId(10L);
        savedUser.setName("Test Student");
        savedUser.setEmail("student@test.com");
        savedUser.setPhone("9876543210");
        savedUser.setRole(User.Role.STUDENT);
        savedUser.setStatus(User.Status.ACTIVE);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserResponse res = authService.register(req);
        assertNotNull(res);
        assertEquals(10L, res.id());
        assertEquals("student@test.com", res.email());
    }

    @Test
    void testLoginWithEmailAndPassword() {
        LoginRequest req = new LoginRequest("student@test.com", null, "password123");
        User user = new User();
        user.setId(10L);
        user.setName("Student");
        user.setEmail("student@test.com");
        user.setPasswordHash("hashed_pwd");
        user.setRole(User.Role.STUDENT);
        user.setStatus(User.Status.ACTIVE);
        user.setActive(true);

        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed_pwd")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("jwt.token.here");
        when(jwtService.generateRefreshTokenValue()).thenReturn("refresh-val");
        when(jwtService.getExpirationMs()).thenReturn(900_000L);

        AuthService.LoginResult result = authService.login(req);
        assertNotNull(result);
        assertEquals("jwt.token.here", result.response().accessToken());
        assertEquals("refresh-val", result.refreshTokenValue());
    }

    @Test
    void testLoginWithPhoneAndPassword() {
        LoginRequest req = new LoginRequest(null, "9876543210", "password123");
        User user = new User();
        user.setId(10L);
        user.setName("Student");
        user.setEmail("student@test.com");
        user.setPhone("9876543210");
        user.setPasswordHash("hashed_pwd");
        user.setRole(User.Role.STUDENT);
        user.setStatus(User.Status.ACTIVE);
        user.setActive(true);

        when(userRepository.findByPhoneCandidates(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed_pwd")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("jwt.token.here");
        when(jwtService.generateRefreshTokenValue()).thenReturn("refresh-val");
        when(jwtService.getExpirationMs()).thenReturn(900_000L);

        AuthService.LoginResult result = authService.login(req);
        assertNotNull(result);
        assertEquals("jwt.token.here", result.response().accessToken());
    }

    @Test
    void testLoginWithWrongPasswordThrowsUnauthorized() {
        LoginRequest req = new LoginRequest("student@test.com", null, "wrongpass");
        User user = new User();
        user.setPasswordHash("hashed_pwd");
        user.setStatus(User.Status.ACTIVE);
        user.setActive(true);

        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpass", "hashed_pwd")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> authService.login(req));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void testLoginWithSuspendedAccountThrowsForbidden() {
        LoginRequest req = new LoginRequest("student@test.com", null, "password123");
        User user = new User();
        user.setStatus(User.Status.SUSPENDED);
        user.setActive(false);

        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(user));

        ApiException ex = assertThrows(ApiException.class, () -> authService.login(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void testForgotPasswordAndResetFlow() {
        User user = new User();
        user.setId(5L);
        user.setEmail("user@test.com");
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));

        String response = authService.forgotPassword("user@test.com");
        assertEquals("If the account exists, password reset instructions have been generated.", response);

        org.mockito.ArgumentCaptor<String> tokenCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("user@test.com"), tokenCaptor.capture());
        String token = tokenCaptor.getValue();
        assertNotNull(token);
        assertTrue(token.length() > 20);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(JwtService.sha256Hex(token));
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(10));

        when(passwordResetTokenRepository.findByTokenHash(JwtService.sha256Hex(token))).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("newpassword123")).thenReturn("new_hash");

        assertDoesNotThrow(() -> authService.resetPassword(token, "newpassword123"));
        assertNotNull(resetToken.getUsedAt());
        verify(userRepository, times(1)).save(user);
    }


    @Test
    void forgotPasswordReturnsSameGenericMessageForUnknownAccount() {
        when(userRepository.findByEmail("missing@test.com")).thenReturn(Optional.empty());

        String response = authService.forgotPassword("missing@test.com");

        assertEquals("If the account exists, password reset instructions have been generated.", response);
        verifyNoInteractions(emailService);
        verify(passwordResetTokenRepository, never()).save(any(PasswordResetToken.class));
    }


    @Test
    void forgotPasswordDoesNotIssueTokensWhenResetDeliveryIsDisabled() {
        AuthService disabledService = new AuthService(
                userRepository, refreshTokenRepository, passwordResetTokenRepository,
                otpService, emailService, jwtService, passwordEncoder, false, 7
        );

        String response = disabledService.forgotPassword("user@test.com");

        assertEquals("If the account exists, password reset instructions have been generated.", response);
        verifyNoInteractions(userRepository, emailService);
        verify(passwordResetTokenRepository, never()).save(any(PasswordResetToken.class));
    }

    @Test
    void testChangePasswordSuccess() {
        User user = new User();
        user.setId(5L);
        user.setPasswordHash("old_hash");
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old_pwd", "old_hash")).thenReturn(true);
        when(passwordEncoder.encode("new_pwd")).thenReturn("new_hash");

        assertDoesNotThrow(() -> authService.changePassword(5L, "old_pwd", "new_pwd"));
        verify(userRepository, times(1)).save(user);
    }

    @Test
    void testDeactivateAccount() {
        User user = new User();
        user.setId(5L);
        user.setPasswordHash("pwd_hash");
        user.setActive(true);
        user.setStatus(User.Status.ACTIVE);

        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("pwd123", "pwd_hash")).thenReturn(true);

        assertDoesNotThrow(() -> authService.deactivateAccount(5L, "pwd123", "Leaving platform"));
        assertFalse(user.isActive());
        assertEquals(User.Status.DEACTIVATED, user.getStatus());
    }
}
