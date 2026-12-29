package com.studentos.auth;

import com.studentos.auth.dto.*;
import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock private AuthService authService;
    @Mock private OtpService otpService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;

    private AuthController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authService, otpService, false, "Lax", 7, "http://localhost:3000,http://127.0.0.1:3000");
        principal = new UserPrincipal(1L, "Test Student", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void testRegisterEndpoint() {
        RegisterRequest req = new RegisterRequest("Test Student", "student@test.com", "9876543210", "password123");
        UserResponse userRes = new UserResponse(1L, "Test Student", "student@test.com", "9876543210", "STUDENT", true, true);
        when(authService.register(req)).thenReturn(userRes);

        ResponseEntity<ApiResponse<UserResponse>> resp = controller.register(req);
        assertNotNull(resp);
        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        assertTrue(resp.getBody().success());
        assertEquals("Test Student", resp.getBody().data().name());
    }

    @Test
    void testLoginEndpoint() {
        LoginRequest req = new LoginRequest("student@test.com", null, "password123");
        AuthResponse authRes = new AuthResponse("token123", "Bearer", 900L, new UserResponse(1L, "Test Student", "student@test.com", "9876543210", "STUDENT", true, true));
        when(authService.login(req)).thenReturn(new AuthService.LoginResult(authRes, "refresh_val"));
        when(authService.getRefreshCookieName()).thenReturn("refresh_token");

        ResponseEntity<ApiResponse<AuthResponse>> resp = controller.login(req, response);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("token123", resp.getBody().data().accessToken());
    }

    @Test
    void refreshRejectsUntrustedBrowserOriginBeforeUsingCookie() {
        when(request.getHeader("Origin")).thenReturn("https://attacker.example");

        assertThrows(com.studentos.common.ApiException.class,
                () -> controller.refresh(request, response));

        verify(authService, never()).refresh(anyString());
    }

    @Test
    void logoutRejectsUntrustedBrowserOriginBeforeRevokingSession() {
        when(request.getHeader("Origin")).thenReturn("https://attacker.example");

        assertThrows(com.studentos.common.ApiException.class,
                () -> controller.logout(request, response));

        verify(authService, never()).logout(any());
    }

    @Test
    void refreshAllowsConfiguredBrowserOrigin() {
        when(request.getHeader("Origin")).thenReturn("http://localhost:3000");
        when(authService.getRefreshCookieName()).thenReturn("refresh_token");
        when(request.getCookies()).thenReturn(new jakarta.servlet.http.Cookie[]{
                new jakarta.servlet.http.Cookie("refresh_token", "refresh-value")
        });
        AuthResponse authRes = new AuthResponse("access", "Bearer", 900L,
                new UserResponse(1L, "Test Student", "student@test.com", "9876543210", "STUDENT", true, true));
        when(authService.refresh("refresh-value"))
                .thenReturn(new AuthService.LoginResult(authRes, "rotated-refresh"));

        ResponseEntity<ApiResponse<AuthResponse>> resp = controller.refresh(request, response);

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        verify(authService).refresh("refresh-value");
    }

    @Test
    void testForgotPasswordEndpoint() {
        ForgotPasswordRequest req = new ForgotPasswordRequest("student@test.com", null);
        when(authService.forgotPassword("student@test.com")).thenReturn("reset-token-xyz");

        ResponseEntity<ApiResponse<String>> resp = controller.forgotPassword(req);
        assertNotNull(resp);
        assertTrue(resp.getBody().success());
        assertEquals("reset-token-xyz", resp.getBody().data());
    }

    @Test
    void testResetPasswordEndpoint() {
        ResetPasswordRequest req = new ResetPasswordRequest("token-123", "newpassword123");

        ResponseEntity<ApiResponse<Void>> resp = controller.resetPassword(req);
        assertNotNull(resp);
        assertTrue(resp.getBody().success());
        verify(authService, times(1)).resetPassword("token-123", "newpassword123");
    }

    @Test
    void testChangePasswordEndpoint() {
        ChangePasswordRequest req = new ChangePasswordRequest("oldpassword", "newpassword123");

        ResponseEntity<ApiResponse<Void>> resp = controller.changePassword(principal, req);
        assertNotNull(resp);
        assertTrue(resp.getBody().success());
        verify(authService, times(1)).changePassword(1L, "oldpassword", "newpassword123");
    }

    @Test
    void testGetSessionsEndpoint() {
        when(authService.getRefreshCookieName()).thenReturn("refresh_token");
        when(authService.getActiveSessions(eq(1L), any())).thenReturn(List.of(
                new SessionView(100L, LocalDateTime.now(), LocalDateTime.now().plusDays(7), true)
        ));

        ResponseEntity<ApiResponse<List<SessionView>>> resp = controller.getSessions(principal, request);
        assertNotNull(resp);
        assertEquals(1, resp.getBody().data().size());
    }
}
