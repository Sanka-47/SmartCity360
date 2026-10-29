package com.smartcity360.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Security: JWT Token Service Tests")
class JwtTokenServiceTest {

    private JwtTokenService jwtTokenService;

    @BeforeEach
    void setUp() {
        jwtTokenService = new JwtTokenService("SmartCity360_UnitTest_SecretKey_1234567890!");
    }

    @Test
    @DisplayName("Should generate a valid signed JWT token")
    void testGenerateToken() {
        String token = jwtTokenService.generateToken("admin_officer", UserRole.ADMIN);

        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3);
        assertTrue(jwtTokenService.validateToken(token));
        assertEquals("admin_officer", jwtTokenService.extractUsername(token));
        assertEquals(UserRole.ADMIN, jwtTokenService.extractRole(token));
    }

    @Test
    @DisplayName("Should fail validation when token is tampered")
    void testTamperedTokenFails() {
        String token = jwtTokenService.generateToken("citizen_user", UserRole.CITIZEN);
        String[] parts = token.split("\\.");

        // Tamper with payload
        String tamperedToken = parts[0] + ".eyJzdWIiOiJoYWNrZXIiLCJyb2xlIjoiQURNSU4ifQ." + parts[2];
        assertFalse(jwtTokenService.validateToken(tamperedToken));
    }

    @Test
    @DisplayName("Should fail validation for null or malformed tokens")
    void testMalformedTokens() {
        assertFalse(jwtTokenService.validateToken(null));
        assertFalse(jwtTokenService.validateToken("invalid.token"));
        assertFalse(jwtTokenService.validateToken("not-a-token"));
    }
}
