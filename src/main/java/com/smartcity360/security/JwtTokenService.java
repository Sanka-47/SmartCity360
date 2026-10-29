package com.smartcity360.security;

import jakarta.enterprise.context.ApplicationScoped;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

/**
 * Service for issuing and validating JSON Web Tokens (JWT) using HMAC-SHA256 (HS256).
 */
@ApplicationScoped
public class JwtTokenService {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String DEFAULT_SECRET = "SmartCity360_SuperSecretSecureKey_2026_Java21_JakartaEE11";
    private static final long DEFAULT_EXPIRATION_SECONDS = 86400; // 24 hours

    private final byte[] secretKey;

    public JwtTokenService() {
        String secret = System.getenv().getOrDefault("JWT_SECRET", DEFAULT_SECRET);
        this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    public JwtTokenService(String customSecret) {
        this.secretKey = customSecret.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Generates a signed JWT token containing subject (username) and role.
     */
    public String generateToken(String username, UserRole role) {
        long exp = Instant.now().getEpochSecond() + DEFAULT_EXPIRATION_SECONDS;
        String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payloadJson = String.format("{\"sub\":\"%s\",\"role\":\"%s\",\"exp\":%d}",
                username, role.name(), exp);

        String encodedHeader = base64UrlEncode(headerJson.getBytes(StandardCharsets.UTF_8));
        String encodedPayload = base64UrlEncode(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signatureInput = encodedHeader + "." + encodedPayload;

        String signature = sign(signatureInput);
        return signatureInput + "." + signature;
    }

    /**
     * Validates the JWT token signature and expiration.
     */
    public boolean validateToken(String token) {
        if (token == null || !token.contains(".")) {
            return false;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return false;
        }

        String signatureInput = parts[0] + "." + parts[1];
        String expectedSignature = sign(signatureInput);

        if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            return false;
        }

        // Check expiration
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        return !isExpired(payload);
    }

    /**
     * Extracts username (sub) from JWT payload.
     */
    public String extractUsername(String token) {
        String payload = extractPayload(token);
        return extractClaim(payload, "sub");
    }

    /**
     * Extracts role from JWT payload.
     */
    public UserRole extractRole(String token) {
        String payload = extractPayload(token);
        String roleStr = extractClaim(payload, "role");
        return roleStr != null ? UserRole.valueOf(roleStr) : UserRole.CITIZEN;
    }

    private String extractPayload(String token) {
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid JWT format");
        }
        return new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
    }

    private String extractClaim(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start == -1) {
            return null;
        }
        start += search.length();
        int end = json.indexOf("\"", start);
        return end != -1 ? json.substring(start, end) : null;
    }

    private boolean isExpired(String payload) {
        String search = "\"exp\":";
        int start = payload.indexOf(search);
        if (start == -1) {
            return true;
        }
        start += search.length();
        int end = payload.indexOf("}", start);
        if (end == -1) {
            end = payload.indexOf(",", start);
        }
        if (end == -1) {
            return true;
        }
        try {
            long exp = Long.parseLong(payload.substring(start, end).trim());
            return Instant.now().getEpochSecond() > exp;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secretKey, HMAC_SHA256));
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return base64UrlEncode(rawHmac);
        } catch (Exception e) {
            throw new RuntimeException("Error computing JWT HMAC signature", e);
        }
    }

    private String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
