package com.studentos.admin;

import com.studentos.auth.RefreshTokenRepository;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.profile.ProfileRepository;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock private UserRepository users;
    @Mock private ProfileRepository profiles;
    @Mock private RefreshTokenRepository refreshTokens;
    @Mock private AuditLogService audit;
    @Mock private AdminRateLimiter rateLimiter;
    @Mock private JdbcTemplate jdbc;

    private AdminUserService userService;

    @BeforeEach
    void setUp() {
        userService = new AdminUserService(users, profiles, refreshTokens, audit, rateLimiter, jdbc);
    }

    @Test
    void testChangeUserStatus() {
        UserPrincipal admin = new UserPrincipal(1L, "Admin User", "admin@test.com", "ADMIN");
        User target = new User();
        target.setName("Student");
        target.setEmail("student@test.com");
        target.setRole(User.Role.STUDENT);
        target.setStatus(User.Status.ACTIVE);

        when(users.findById(2L)).thenReturn(Optional.of(target));
        when(users.save(any(User.class))).thenReturn(target);

        AdminDtos.UserView updated = userService.changeStatus(admin, 2L, User.Status.SUSPENDED, new AdminDtos.StatusRequest("Violation", 7));
        assertNotNull(updated);
        assertEquals("SUSPENDED", updated.status());
        verify(audit, times(1)).record(eq(admin), eq("USER_SUSPENDED"), eq("USER"), eq(2L), anyString());
    }

    @Test
    void testSuperAdminChangeRole() {
        UserPrincipal superAdmin = new UserPrincipal(1L, "Super Admin", "super@test.com", "SUPER_ADMIN");
        User target = new User();
        target.setName("User");
        target.setEmail("user@test.com");
        target.setRole(User.Role.STUDENT);

        when(users.findById(5L)).thenReturn(Optional.of(target));
        when(users.save(any(User.class))).thenReturn(target);

        AdminDtos.UserView updated = userService.changeRole(superAdmin, 5L, "MODERATOR");
        assertNotNull(updated);
        assertEquals("MODERATOR", updated.role());
        verify(audit, times(1)).record(eq(superAdmin), eq("ROLE_CHANGED"), eq("USER"), eq(5L), anyString());
    }

    @Test
    void testNonSuperAdminCannotChangeRole() {
        UserPrincipal admin = new UserPrincipal(1L, "Admin User", "admin@test.com", "ADMIN");
        assertThrows(ApiException.class, () -> userService.changeRole(admin, 5L, "SUPER_ADMIN"));
    }

    @Test
    void testSelfRoleChangeBlocked() {
        UserPrincipal superAdmin = new UserPrincipal(1L, "Super Admin", "super@test.com", "SUPER_ADMIN");
        assertThrows(ApiException.class, () -> userService.changeRole(superAdmin, 1L, "STUDENT"));
    }
}
