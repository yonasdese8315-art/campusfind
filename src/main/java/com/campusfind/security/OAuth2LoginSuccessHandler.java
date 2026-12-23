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
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Handles successful OAuth2 login (Google Sign-In)
 * Creates or updates user account and generates JWT token
 */
@Component
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {
    
    private static final Logger log = LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);
    
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserService userService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final String frontendBaseUrl;
    
    public OAuth2LoginSuccessHandler(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            UserService userService,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.userService = userService;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.frontendBaseUrl = frontendBaseUrl;
    }
    
    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {
        
        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        OAuth2User oauthUser = oauthToken.getPrincipal();
        
        // Extract user info from Google
        String email = oauthUser.getAttribute("email");
        String fullName = oauthUser.getAttribute("name");
        Boolean emailVerified = oauthUser.getAttribute("email_verified");
        
        if (email == null || email.isBlank()) {
            log.error("Email not provided by OAuth2 provider");
            redirectToErrorPage(response, "Email not provided by authentication provider");
            return;
        }
        
        try {
            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            // Find or create user
            User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                    .orElseGet(() -> createOAuth2User(normalizedEmail, fullName, emailVerified));
            
            // Check if account is active
            if (user.getAccountStatus() != AccountStatus.ACTIVE) {
                log.warn("OAuth2 login attempted for inactive account: {}", normalizedEmail);
                redirectToErrorPage(response, "Account is not active");
                return;
            }
            
            // Load assigned roles from database (fallback to USER if none found)
            List<String> roles = userRoleRepository.findWithRoleByUserId(user.getUserId()).stream()
                    .map(UserRole::getRole)
                    .map(Role::getRoleName)
                    .sorted()
                    .toList();
            if (roles.isEmpty()) {
                roles = List.of(RoleName.USER.name());
            }
            
            // Create CustomUserDetails
            CustomUserDetails userDetails = new CustomUserDetails(user, roles);
            
            // Generate JWT token
            String jwtToken = jwtService.generateToken(userDetails);
            
            // Redirect to frontend with token
            String redirectUrl = UriComponentsBuilder.fromUriString(frontendBaseUrl)
                    .path("/oauth2/callback")
                    .queryParam("token", jwtToken)
                    .encode()
                    .build()
                    .toUriString();
            
            log.info("OAuth2 login successful for user: {}", normalizedEmail);
            getRedirectStrategy().sendRedirect(request, response, redirectUrl);
            
        } catch (Exception e) {
            log.error("Error processing OAuth2 login", e);
            redirectToErrorPage(response, "Authentication failed. Please try again.");
        }
    }
    
    /**
     * Create new user from OAuth2 data
     */
    private User createOAuth2User(String email, String fullName, Boolean emailVerified) {
        log.info("Creating new user from OAuth2: {}", email);
        
        String resolvedName = (fullName == null || fullName.isBlank()) ? "Google User" : fullName.trim();
        if (resolvedName.length() > 100) {
            resolvedName = resolvedName.substring(0, 100);
        }
        
        User user = new User();
        user.setEmail(email);
        user.setFullName(resolvedName);
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString())); // OAuth2 users don't use passwords
        user.setUserType(UserType.EXTERNAL); // Default to EXTERNAL for Google users
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(emailVerified != null && emailVerified);
        user.setPhoneVerified(false);
        user.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        
        user = userRepository.save(user);
        
        // Assign USER role
        Role userRole = userService.findOrCreateRole(RoleName.USER);
        UserRole ur = new UserRole();
        ur.setId(new UserRoleId(user.getUserId(), userRole.getRoleId()));
        ur.setUser(user);
        ur.setRole(userRole);
        userRoleRepository.save(ur);
        
        return user;
    }
    
    /**
     * Redirect to frontend error page
     */
    private void redirectToErrorPage(HttpServletResponse response, String message) throws IOException {
        String redirectUrl = UriComponentsBuilder.fromUriString(frontendBaseUrl)
                .path("/login")
                .queryParam("error", message)
                .encode()
                .build()
                .toUriString();
        
        response.sendRedirect(redirectUrl);
    }
}
