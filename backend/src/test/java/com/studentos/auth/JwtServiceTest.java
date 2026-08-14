package com.studentos.auth;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void generatesAndValidatesSubjectRoleExpirationAndIssuer() {
        JwtService service = new JwtService(secret(), 60_000, "studentos-test");
        User user = new User();
        user.setId(42L);
        user.setRole(User.Role.STUDENT);

        String token = service.generateAccessToken(user);

        assertTrue(service.isValid(token));
        assertFalse(service.isExpired(token));
        assertEquals(42L, service.extractUserId(token));
        assertEquals("STUDENT", service.extractRole(token));
    }

    @Test
    void rejectsTokenFromDifferentIssuer() {
        User user = new User();
        user.setId(7L);
        String sharedSecret = secret();
        String token = new JwtService(sharedSecret, 60_000, "issuer-a").generateAccessToken(user);
        assertFalse(new JwtService(sharedSecret, 60_000, "issuer-b").isValid(token));
    }

    @Test
    void rejectsWeakOrMalformedSecrets() {
        assertThrows(IllegalStateException.class, () -> new JwtService("not-base64", 60_000, "issuer"));
        assertThrows(IllegalStateException.class,
                () -> new JwtService(Base64.getEncoder().encodeToString(new byte[16]), 60_000, "issuer"));
    }

    private static String secret() {
        byte[] bytes = new byte[64];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
