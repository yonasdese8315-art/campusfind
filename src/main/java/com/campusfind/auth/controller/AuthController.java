package com.campusfind.auth.controller;

import com.campusfind.auth.dto.AuthResponse;
import com.campusfind.auth.dto.LoginRequest;
import com.campusfind.auth.dto.RegisterRequest;
import com.campusfind.auth.service.AuthService;
import com.campusfind.common.response.ApiResponse;
import com.campusfind.security.EndpointRateLimiter;
import com.campusfind.security.JwtService;
import com.campusfind.security.TokenRevocationService;
import com.campusfind.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String BEARER_PREFIX = "Bearer ";
    private static final int REGISTER_MAX_PER_HOUR = 10;
    private static final int LOGIN_MAX_PER_15_MIN = 25;

    private final AuthService authService;
    private final JwtService jwtService;
    private final TokenRevocationService tokenRevocationService;
    private final EndpointRateLimiter rateLimiter;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            TokenRevocationService tokenRevocationService,
            EndpointRateLimiter rateLimiter) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.tokenRevocationService = tokenRevocationService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {
        String remoteAddress = httpRequest == null ? "unknown" : httpRequest.getRemoteAddr();
        if (!rateLimiter.allow("register", remoteAddress, REGISTER_MAX_PER_HOUR, Duration.ofHours(1).toMillis())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many registration attempts. Please try again later.");
        }
        return ApiResponse.ok("User registered successfully", authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        String remoteAddress = httpRequest == null ? "unknown" : httpRequest.getRemoteAddr();
        if (!rateLimiter.allow("login", remoteAddress, LOGIN_MAX_PER_15_MIN, Duration.ofMinutes(15).toMillis())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many login attempts from this address. Please try again in a few minutes.");
        }
        return ApiResponse.ok("Login successful", authService.login(request));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        revokeBearerTokenIfPresent(request);
        SecurityContextHolder.clearContext();
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate");
    }

    private void revokeBearerTokenIfPresent(HttpServletRequest request) {
        if (request == null) {
            return;
        }
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return;
        }
        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return;
        }
        try {
            String key = jwtService.extractRevocationKey(token);
            long expiresAt = jwtService.extractExpirationEpochSeconds(token);
            tokenRevocationService.revoke(key, expiresAt);
        } catch (RuntimeException ignored) {
            // Invalid or already-expired tokens do not need to be stored.
        }
    }
}
