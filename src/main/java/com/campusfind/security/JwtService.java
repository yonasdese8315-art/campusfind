package com.campusfind.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class JwtService {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_BYTES = 32;
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final long expirationMs;

    public JwtService(
            ObjectMapper objectMapper,
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes");
        }
        if (expirationMs <= 0) {
            throw new IllegalStateException("app.jwt.expiration-ms must be positive");
        }
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMs = expirationMs;
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    public String generateToken(CustomUserDetails userDetails) {
        long nowSeconds = Instant.now().getEpochSecond();
        long expiresAtSeconds = nowSeconds + Math.max(1L, expirationMs / 1000L);

        Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");

        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .sorted()
                .toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("jti", UUID.randomUUID().toString());
        payload.put("sub", userDetails.getUsername());
        payload.put("userId", userDetails.getUserId());
        payload.put("roles", roles);
        payload.put("iat", nowSeconds);
        payload.put("pwdv", userDetails.getUser().getPasswordChangedAt() == null
                ? 0L
                : userDetails.getUser().getPasswordChangedAt().toInstant(java.time.ZoneOffset.UTC).toEpochMilli());
        payload.put("exp", expiresAtSeconds);

        try {
            String encodedHeader = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(header));
            String encodedPayload = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = encodedHeader + "." + encodedPayload;
            String signature = sign(signingInput);
            return signingInput + "." + signature;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate JWT token", ex);
        }
    }

    public String extractUsername(String token) {
        Object subject = parseAndVerifyClaims(token).get("sub");
        if (!(subject instanceof String str) || str.isBlank()) {
            throw new IllegalArgumentException("JWT subject is missing");
        }
        return str;
    }

    public Integer extractUserId(String token) {
        Object userIdObj = parseAndVerifyClaims(token).get("userId");
        return userIdObj instanceof Number num ? num.intValue() : null;
    }

    public String extractRevocationKey(String token) {
        Map<String, Object> claims = parseAndVerifyClaims(token);
        Object jti = claims.get("jti");
        if (jti instanceof String str && !str.isBlank()) {
            return str;
        }
        return TokenRevocationService.fallbackKey(token);
    }

    public long extractExpirationEpochSeconds(String token) {
        Object expObj = parseAndVerifyClaims(token).get("exp");
        return expObj instanceof Number num ? num.longValue() : 0L;
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            Map<String, Object> claims = parseAndVerifyClaims(token);
            boolean identityMatches;
            Object userIdObj = claims.get("userId");
            if (userDetails instanceof CustomUserDetails custom && userIdObj instanceof Number num) {
                Object passwordVersionClaim = claims.get("pwdv");
                long tokenPasswordVersion = passwordVersionClaim instanceof Number version ? version.longValue() : 0L;
                long currentPasswordVersion = custom.getUser().getPasswordChangedAt() == null
                        ? 0L
                        : custom.getUser().getPasswordChangedAt().toInstant(java.time.ZoneOffset.UTC).toEpochMilli();
                identityMatches = Objects.equals(num.intValue(), custom.getUserId())
                        && tokenPasswordVersion == currentPasswordVersion;
            } else {
                Object subject = claims.get("sub");
                identityMatches = subject instanceof String str
                        && str.equalsIgnoreCase(userDetails.getUsername());
            }

            return identityMatches
                    && userDetails.isEnabled()
                    && userDetails.isAccountNonLocked()
                    && userDetails.isAccountNonExpired()
                    && userDetails.isCredentialsNonExpired();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private Map<String, Object> parseAndVerifyClaims(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("JWT token is blank");
        }
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank() || parts[2].isBlank()) {
            throw new IllegalArgumentException("Invalid JWT format");
        }

        try {
            Map<String, Object> header = objectMapper.readValue(URL_DECODER.decode(parts[0]), MAP_TYPE);
            if (!"HS256".equals(header.get("alg"))) {
                throw new IllegalArgumentException("Unsupported JWT algorithm");
            }

            String expectedSignature = sign(parts[0] + "." + parts[1]);
            byte[] providedSigBytes = URL_DECODER.decode(parts[2]);
            byte[] expectedSigBytes = URL_DECODER.decode(expectedSignature);
            if (!MessageDigest.isEqual(providedSigBytes, expectedSigBytes)) {
                throw new IllegalArgumentException("Invalid JWT signature");
            }

            Map<String, Object> claims = objectMapper.readValue(URL_DECODER.decode(parts[1]), MAP_TYPE);
            Object expObj = claims.get("exp");
            if (!(expObj instanceof Number expNum)) {
                throw new IllegalArgumentException("JWT expiration claim is missing");
            }
            if (expNum.longValue() <= Instant.now().getEpochSecond()) {
                throw new IllegalArgumentException("JWT token is expired");
            }
            return claims;
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid JWT token", ex);
        }
    }

    private String sign(String signingInput) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
        byte[] rawSig = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        return URL_ENCODER.encodeToString(rawSig);
    }
}
