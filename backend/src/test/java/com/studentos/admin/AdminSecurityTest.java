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
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminSecurityTest {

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
    void studentCannotModifyUserRoles() {
        UserPrincipal student = new UserPrincipal(10L, "Student User", "student@test.com", "STUDENT");
        ApiException ex = assertThrows(ApiException.class, () -> userService.changeRole(student, 20L, "ADMIN"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void adminCannotModifySuperAdminAccount() {
        UserPrincipal admin = new UserPrincipal(2L, "Admin User", "admin@test.com", "ADMIN");
        User superAdmin = new User();
        superAdmin.setName("Super Admin");
        superAdmin.setRole(User.Role.SUPER_ADMIN);

        when(users.findById(1L)).thenReturn(Optional.of(superAdmin));

        ApiException ex = assertThrows(ApiException.class, () -> userService.changeStatus(admin, 1L, User.Status.SUSPENDED, new AdminDtos.StatusRequest("Reason", 1)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void preventSoleSuperAdminDemotion() {
        UserPrincipal superAdmin = new UserPrincipal(1L, "Super Admin", "super@test.com", "SUPER_ADMIN");
        User target = new User();
        target.setName("Target SuperAdmin");
        target.setRole(User.Role.SUPER_ADMIN);

        when(users.findById(2L)).thenReturn(Optional.of(target));
        when(users.countByRole(User.Role.SUPER_ADMIN)).thenReturn(1L);

        ApiException ex = assertThrows(ApiException.class, () -> userService.changeRole(superAdmin, 2L, "ADMIN"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void preventAdminFromDisablingSelf() {
        UserPrincipal admin = new UserPrincipal(5L, "Admin Five", "admin5@test.com", "ADMIN");
        User target = new User();
        target.setName("Admin 5");
        target.setRole(User.Role.ADMIN);
        try {
            var field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, 5L);
        } catch (Exception ignored) {}

        when(users.findById(5L)).thenReturn(Optional.of(target));

        ApiException ex = assertThrows(ApiException.class, () -> userService.changeStatus(admin, 5L, User.Status.SUSPENDED, new AdminDtos.StatusRequest("Self suspend", 1)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
