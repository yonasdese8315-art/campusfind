package com.campusfind.security;

import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "CampusFindTestJwtSecretKey2026MustBeAtLeast32BytesLong";

    @Test
    void generatesAndValidatesTokenForActiveUser() {
        JwtService jwtService = new JwtService(new ObjectMapper(), SECRET, 3600_000L);
        User user = buildUser(1, "user@campusfind.edu", AccountStatus.ACTIVE);
        CustomUserDetails details = new CustomUserDetails(user, List.of("USER", "OFFICER"));

        String token = jwtService.generateToken(details);

        assertEquals(3, token.split("\\.").length);
        assertEquals("user@campusfind.edu", jwtService.extractUsername(token));
        assertEquals(1, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token, details));
    }

    @Test
    void remainsValidWhenUserUpdatesEmailWithSameUserId() {
        JwtService jwtService = new JwtService(new ObjectMapper(), SECRET, 3600_000L);
        User beforeEmailUpdate = buildUser(1, "old@campusfind.edu", AccountStatus.ACTIVE);
        String token = jwtService.generateToken(new CustomUserDetails(beforeEmailUpdate, List.of("USER")));

        User afterEmailUpdate = buildUser(1, "new@campusfind.edu", AccountStatus.ACTIVE);
        assertTrue(jwtService.isTokenValid(token, new CustomUserDetails(afterEmailUpdate, List.of("USER"))));

        User differentUser = buildUser(2, "old@campusfind.edu", AccountStatus.ACTIVE);
        assertFalse(jwtService.isTokenValid(token, new CustomUserDetails(differentUser, List.of("USER"))));
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwtService = new JwtService(new ObjectMapper(), SECRET, 3600_000L);
        User user = buildUser(1, "user@campusfind.edu", AccountStatus.ACTIVE);
        CustomUserDetails details = new CustomUserDetails(user, List.of("USER"));

        String token = jwtService.generateToken(details);
        String tampered = token.substring(0, token.length() - 2) + "aa";

        assertFalse(jwtService.isTokenValid(tampered, details));
        assertThrows(IllegalArgumentException.class, () -> jwtService.extractUsername(tampered));
    }

    @Test
    void rejectsTokenForSuspendedOrInactiveUser() {
        JwtService jwtService = new JwtService(new ObjectMapper(), SECRET, 3600_000L);
        User activeUser = buildUser(1, "user@campusfind.edu", AccountStatus.ACTIVE);
        String token = jwtService.generateToken(new CustomUserDetails(activeUser, List.of("USER")));

        User suspendedUser = buildUser(1, "user@campusfind.edu", AccountStatus.SUSPENDED);
        assertFalse(jwtService.isTokenValid(token, new CustomUserDetails(suspendedUser, List.of("USER"))));

        User inactiveUser = buildUser(1, "user@campusfind.edu", AccountStatus.INACTIVE);
        assertFalse(jwtService.isTokenValid(token, new CustomUserDetails(inactiveUser, List.of("USER"))));
    }

    private User buildUser(Integer userId, String email, AccountStatus status) {
        User user = new User();
        user.setUserId(userId);
        user.setFullName("Test User");
        user.setEmail(email);
        user.setPasswordHash("hashed");
        user.setUserType(UserType.STUDENT);
        user.setAccountStatus(status);
        return user;
    }
}
