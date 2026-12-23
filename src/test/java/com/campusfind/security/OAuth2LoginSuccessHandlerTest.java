package com.campusfind.security;

import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.RoleName;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserRoleId;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import com.campusfind.user.service.UserService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuth2LoginSuccessHandlerTest {

    private static final String FRONTEND_BASE_URL = "http://localhost:5173";
    private static final String JWT_SECRET = "CampusFindTestJwtSecretKey2026MustBeAtLeast32BytesLong";

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private UserService userService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private JwtService jwtService;
    private OAuth2LoginSuccessHandler handler;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(objectMapper, JWT_SECRET, 3600000L);
        handler = new OAuth2LoginSuccessHandler(
                userRepository, userRoleRepository, userService, jwtService, passwordEncoder, FRONTEND_BASE_URL);
    }

    @Test
    void existingAdminRetainsAssignedRolesInJwt() throws Exception {
        User admin = new User();
        admin.setUserId(42);
        admin.setEmail("admin@bdu.edu.et");
        admin.setFullName("Campus Admin");
        admin.setAccountStatus(AccountStatus.ACTIVE);

        Role adminRole = new Role();
        adminRole.setRoleId(3);
        adminRole.setRoleName("ADMIN");
        UserRole assignment = new UserRole();
        assignment.setId(new UserRoleId(42, 3));
        assignment.setUser(admin);
        assignment.setRole(adminRole);

        when(userRepository.findByEmailIgnoreCase("admin@bdu.edu.et")).thenReturn(Optional.of(admin));
        when(userRoleRepository.findWithRoleByUserId(42)).thenReturn(List.of(assignment));

        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(
                new MockHttpServletRequest(),
                response,
                oauthToken(Map.of("email", "Admin@BDU.edu.et", "name", "Campus Admin", "email_verified", true)));

        String redirected = response.getRedirectedUrl();
        assertNotNull(redirected);
        assertTrue(redirected.startsWith(FRONTEND_BASE_URL + "/oauth2/callback?token="));

        String token = UriComponentsBuilder.fromUriString(redirected).build().getQueryParams().getFirst("token");
        Map<String, Object> claims = decodeClaims(token);
        assertEquals(List.of("ROLE_ADMIN"), claims.get("roles"));
    }

    @Test
    void newGoogleUserGetsRandomBcryptPasswordAndUserRole() throws Exception {
        Role userRole = new Role();
        userRole.setRoleId(1);
        userRole.setRoleName("USER");

        when(userRepository.findByEmailIgnoreCase("student@gmail.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setUserId(101);
            return saved;
        });
        when(userService.findOrCreateRole(RoleName.USER)).thenReturn(userRole);
        when(userRoleRepository.findWithRoleByUserId(101)).thenReturn(List.of());

        String longName = "A".repeat(120);
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(
                new MockHttpServletRequest(),
                response,
                oauthToken(Map.of("email", " Student@Gmail.com ", "name", longName, "email_verified", true)));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User created = userCaptor.getValue();
        assertEquals("student@gmail.com", created.getEmail());
        assertEquals(100, created.getFullName().length());
        assertEquals(UserType.EXTERNAL, created.getUserType());
        assertTrue(created.getPasswordHash().startsWith("$2"));
        assertTrue(created.isEmailVerified());

        verify(userRoleRepository).save(any(UserRole.class));

        String redirected = response.getRedirectedUrl();
        assertNotNull(redirected);
        String token = UriComponentsBuilder.fromUriString(redirected).build().getQueryParams().getFirst("token");
        Map<String, Object> claims = decodeClaims(token);
        assertEquals(List.of("ROLE_USER"), claims.get("roles"));
    }

    @Test
    void inactiveUserRedirectsToFrontendLoginWithEncodedError() throws Exception {
        User suspended = new User();
        suspended.setUserId(55);
        suspended.setEmail("blocked@gmail.com");
        suspended.setAccountStatus(AccountStatus.SUSPENDED);
        when(userRepository.findByEmailIgnoreCase("blocked@gmail.com")).thenReturn(Optional.of(suspended));

        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(
                new MockHttpServletRequest(),
                response,
                oauthToken(Map.of("email", "blocked@gmail.com", "name", "Blocked User")));

        assertEquals(
                FRONTEND_BASE_URL + "/login?error=Account%20is%20not%20active",
                response.getRedirectedUrl());
    }

    @Test
    void missingEmailRedirectsToFrontendLoginWithError() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(
                new MockHttpServletRequest(),
                response,
                oauthToken(Map.of("name", "No Email User")));

        assertEquals(
                FRONTEND_BASE_URL + "/login?error=Email%20not%20provided%20by%20authentication%20provider",
                response.getRedirectedUrl());
    }

    private OAuth2AuthenticationToken oauthToken(Map<String, Object> attributes) {
        String key = attributes.containsKey("email") ? "email" : "name";
        OAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                attributes,
                key);
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
    }

    private Map<String, Object> decodeClaims(String token) throws Exception {
        assertNotNull(token);
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        return objectMapper.readValue(payload, new TypeReference<>() {});
    }
}
