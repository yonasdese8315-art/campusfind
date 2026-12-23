package com.campusfind.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.ConnectException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmailServiceTest {

    private EmailService emailService;

    @AfterEach
    void tearDown() {
        if (emailService != null) {
            emailService.shutdownExecutor();
        }
    }

    @Test
    void setsUrgentHeadersAndRetriesTransientFailuresWithinDeadline() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        AtomicInteger attempts = new AtomicInteger();
        doAnswer(invocation -> {
            if (attempts.incrementAndGet() == 1) {
                throw new MailSendException("Temporary glitch");
            }
            return null;
        }).when(mailSender).send(any(MimeMessage.class));

        emailService = configuredService(mailSender, 45_000L);

        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline("user@gmail.com", "123456", 50);

        assertTrue(result.sent());
        assertEquals(2, attempts.get());
        assertTrue(result.elapsedMs() < 50_000L);
        assertEquals("1", headerValue(message, "X-Priority"));
        assertEquals("urgent", headerValue(message, "Priority"));
        assertEquals("high", headerValue(message, "Importance"));
    }

    @Test
    void failsImmediatelyOnAuthFailureWithoutRetrying() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailAuthenticationException(new AuthenticationFailedException("Bad credentials")))
                .when(mailSender).send(any(MimeMessage.class));

        emailService = configuredService(mailSender, 45_000L);

        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline("user@gmail.com", "123456", 50);

        assertFalse(result.sent());
        assertEquals(EmailService.FailureReason.AUTH_FAILED, result.reason());
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void failsImmediatelyWhenSmtpPortIsRefused() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("Connection failed", new ConnectException("Connection refused")))
                .when(mailSender).send(any(MimeMessage.class));

        emailService = configuredService(mailSender, 45_000L);

        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline("user@gmail.com", "123456", 50);

        assertFalse(result.sent());
        assertEquals(EmailService.FailureReason.CONNECTION_BLOCKED, result.reason());
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void enforcesHardDeadlineTimeout() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doAnswer(invocation -> {
            Thread.sleep(5_000L);
            return null;
        }).when(mailSender).send(any(MimeMessage.class));

        emailService = configuredService(mailSender, 1_000L);

        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline("user@gmail.com", "123456", 50);

        assertFalse(result.sent());
        assertEquals(EmailService.FailureReason.TIMEOUT, result.reason());
        assertTrue(result.elapsedMs() < 3_000L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendsViaBrevoHttpsApiWhenApiKeyConfigured() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> okResponse = mock(HttpResponse.class);
        when(okResponse.statusCode()).thenReturn(201);
        when(okResponse.body()).thenReturn("{\"messageId\":\"<msg-1>\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(okResponse);

        emailService = new EmailService(mailSender, new ObjectMapper(), httpClient, 45_000L);
        ReflectionTestUtils.setField(emailService, "brevoApiKey", "xkeysib-test-key");
        ReflectionTestUtils.setField(emailService, "mailUsername", "sender@gmail.com");

        assertTrue(emailService.isMailConfigured());
        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline("student@gmail.com", "987654", 50);

        assertTrue(result.sent());
        verifyNoInteractions(mailSender);
        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        assertEquals("https://api.brevo.com/v3/smtp/email", requestCaptor.getValue().uri().toString());
        assertEquals("xkeysib-test-key", requestCaptor.getValue().headers().firstValue("api-key").orElse(""));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendsViaResendHttpsApiAndFailsFastOnUnauthorized() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> unauthorized = mock(HttpResponse.class);
        when(unauthorized.statusCode()).thenReturn(401);
        when(unauthorized.body()).thenReturn("{\"message\":\"API key is invalid\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(unauthorized);

        emailService = new EmailService(mailSender, new ObjectMapper(), httpClient, 45_000L);
        ReflectionTestUtils.setField(emailService, "resendApiKey", "re_bad_key");

        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline("student@gmail.com", "987654", 50);

        assertFalse(result.sent());
        assertEquals(EmailService.FailureReason.AUTH_FAILED, result.reason());
        assertTrue(result.message().contains("API key is invalid"));
        verifyNoInteractions(mailSender);
        verify(httpClient, times(1)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void retriesTransientResend503AndSucceeds() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> errorResponse = mock(HttpResponse.class);
        HttpResponse<String> okResponse = mock(HttpResponse.class);
        when(errorResponse.statusCode()).thenReturn(503);
        when(errorResponse.body()).thenReturn("{\"message\":\"Temporary outage\"}");
        when(okResponse.statusCode()).thenReturn(200);
        when(okResponse.body()).thenReturn("{\"id\":\"re_123\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(errorResponse)
                .thenReturn(okResponse);

        emailService = new EmailService(mailSender, new ObjectMapper(), httpClient, 45_000L);
        ReflectionTestUtils.setField(emailService, "resendApiKey", "re_good_key");

        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline("student@gmail.com", "987654", 50);

        assertTrue(result.sent());
        verify(httpClient, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    private EmailService configuredService(JavaMailSender mailSender, long deadlineMs) {
        EmailService service = new EmailService(mailSender, deadlineMs);
        ReflectionTestUtils.setField(service, "mailUsername", "sender@gmail.com");
        ReflectionTestUtils.setField(service, "mailPassword", "abcdefghijklmnop");
        ReflectionTestUtils.setField(service, "fromEmail", "");
        return service;
    }

    private String headerValue(MimeMessage message, String name) {
        try {
            return message.getHeader(name, null);
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }
}
