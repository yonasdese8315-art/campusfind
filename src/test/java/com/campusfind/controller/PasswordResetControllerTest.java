package com.campusfind.controller;

import com.campusfind.dto.request.ForgotPasswordRequest;
import com.campusfind.dto.request.RequestOTPRequest;
import com.campusfind.service.PasswordResetOTPService;
import com.campusfind.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordResetControllerTest {
    private static final String EMAIL = "registered@example.invalid";
    private static final String RESET_LINK = "http://localhost:5173/forgot-password?token=local-token";

    @Test
    void enabledLoopbackRequestReturnsBrowserResetLink() {
        PasswordResetService passwordResetService = mock(PasswordResetService.class);
        PasswordResetOTPService otpService = mock(PasswordResetOTPService.class);
        when(passwordResetService.requestPasswordReset(eq(EMAIL), eq("127.0.0.1"), eq(true)))
                .thenReturn(RESET_LINK);
        PasswordResetController controller = new PasswordResetController(
                passwordResetService, otpService, true);

        var response = controller.forgotPassword(request(), requestFrom("127.0.0.1"));

        assertEquals(202, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(RESET_LINK, response.getBody().data().devResetLink());
    }

    @Test
    void enabledRemoteRequestNeverReturnsBrowserResetLink() {
        PasswordResetService passwordResetService = mock(PasswordResetService.class);
        PasswordResetOTPService otpService = mock(PasswordResetOTPService.class);
        when(passwordResetService.requestPasswordReset(eq(EMAIL), eq("203.0.113.10"), eq(false)))
                .thenReturn(null);
        PasswordResetController controller = new PasswordResetController(
                passwordResetService, otpService, true);

        var response = controller.forgotPassword(request(), requestFrom("203.0.113.10"));

        assertEquals(202, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertNull(response.getBody().data());
        verify(passwordResetService).requestPasswordReset(EMAIL, "203.0.113.10", false);
    }

    @Test
    void disabledDevelopmentModeNeverReturnsBrowserResetLink() {
        PasswordResetService passwordResetService = mock(PasswordResetService.class);
        PasswordResetOTPService otpService = mock(PasswordResetOTPService.class);
        when(passwordResetService.requestPasswordReset(eq(EMAIL), eq("127.0.0.1"), eq(false)))
                .thenReturn(null);
        PasswordResetController controller = new PasswordResetController(
                passwordResetService, otpService, false);

        var response = controller.forgotPassword(request(), requestFrom("127.0.0.1"));

        assertEquals(202, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertNull(response.getBody().data());
    }

    @Test
    void requestOtpPassesClientIpToRateLimitedService() {
        PasswordResetService passwordResetService = mock(PasswordResetService.class);
        PasswordResetOTPService otpService = mock(PasswordResetOTPService.class);
        LocalDateTime expiry = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5);
        when(otpService.generateAndSendOTP(EMAIL, "198.51.100.5")).thenReturn(expiry);
        when(otpService.getOTPExpirySeconds()).thenReturn(300);
        PasswordResetController controller = new PasswordResetController(
                passwordResetService, otpService, false);

        var response = controller.requestOTP(new RequestOTPRequest(EMAIL), requestFrom("198.51.100.5"));

        assertEquals(202, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(300, response.getBody().data().expirySeconds());
        verify(otpService).generateAndSendOTP(EMAIL, "198.51.100.5");
    }

    private ForgotPasswordRequest request() {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail(EMAIL);
        return request;
    }

    private MockHttpServletRequest requestFrom(String remoteAddress) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddress);
        return request;
    }
}
