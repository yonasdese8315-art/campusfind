package com.campusfind.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String PLACEHOLDER_EMAIL = "your-email@gmail.com";
    private static final String PLACEHOLDER_PASSWORD = "your-app-password";
    private static final String SENDER_DISPLAY_NAME = "CampusFind — BDU Lost & Found";
    private static final String RESEND_DEFAULT_FROM = "onboarding@resend.dev";
    private static final URI BREVO_SEND_URI = URI.create("https://api.brevo.com/v3/smtp/email");
    private static final URI RESEND_SEND_URI = URI.create("https://api.resend.com/emails");
    private static final long MAX_OTP_DELIVERY_DEADLINE_MS = 50_000L;
    private static final int MAX_OTP_SEND_ATTEMPTS = 3;

    private static final Map<String, String> URGENT_HEADERS = Map.of(
            "X-Priority", "1",
            "Priority", "urgent",
            "Importance", "high",
            "Auto-Submitted", "auto-generated",
            "X-Auto-Response-Suppress", "All"
    );

    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final long otpDeliveryDeadlineMs;
    private final ExecutorService otpMailExecutor;
    private final ExecutorService backgroundMailExecutor;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.mail.from:}")
    private String fromEmail;

    @Value("${spring.mail.host:smtp.gmail.com}")
    private String mailHost = "smtp.gmail.com";

    @Value("${spring.mail.port:587}")
    private int mailPort = 587;

    @Value("${app.mail.brevo.api-key:}")
    private String brevoApiKey = "";

    @Value("${app.mail.resend.api-key:}")
    private String resendApiKey = "";

    @Autowired
    public EmailService(
            JavaMailSender mailSender,
            ObjectMapper objectMapper,
            @Value("${app.mail.otp-delivery-deadline-ms:45000}") long otpDeliveryDeadlineMs) {
        this(
                mailSender,
                objectMapper,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                otpDeliveryDeadlineMs);
    }

    EmailService(JavaMailSender mailSender, long otpDeliveryDeadlineMs) {
        this(
                mailSender,
                new ObjectMapper(),
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                otpDeliveryDeadlineMs);
    }

    EmailService(
            JavaMailSender mailSender,
            ObjectMapper objectMapper,
            HttpClient httpClient,
            long otpDeliveryDeadlineMs) {
        this.mailSender = mailSender;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
        // Strictly bound OTP delivery attempts under the 50-second maximum delay ceiling.
        this.otpDeliveryDeadlineMs = Math.max(1_000L, Math.min(otpDeliveryDeadlineMs, MAX_OTP_DELIVERY_DEADLINE_MS));
        AtomicInteger threadIndex = new AtomicInteger(1);
        this.otpMailExecutor = Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "otp-mail-" + threadIndex.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        });
        AtomicInteger bgThreadIndex = new AtomicInteger(1);
        this.backgroundMailExecutor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "bg-mail-" + bgThreadIndex.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        });
    }

    @PostConstruct
    void logActiveTransport() {
        if (isBrevoConfigured()) {
            log.info("Email transport active: Brevo HTTPS API (port 443)");
            if (resolveConfiguredSenderAddress() == null) {
                log.warn("BREVO_API_KEY is set without EMAIL_FROM/EMAIL_USERNAME; Brevo calls will fail until sender email is set.");
            }
        } else if (isResendConfigured()) {
            log.info("Email transport active: Resend HTTPS API (port 443)");
            if (fromEmail == null || fromEmail.isBlank()) {
                log.warn("Resend is using default sandbox sender {}. Set EMAIL_FROM to a verified domain address to deliver to external users.", RESEND_DEFAULT_FROM);
            }
        } else if (isSmtpConfigured()) {
            log.info("Email transport active: SMTP {}:{}", mailHost, mailPort);
        } else {
            log.warn("Email transport NOT configured. Set BREVO_API_KEY, RESEND_API_KEY, or EMAIL_USERNAME/EMAIL_PASSWORD.");
        }
    }

    @PreDestroy
    public void shutdownExecutor() {
        otpMailExecutor.shutdownNow();
        backgroundMailExecutor.shutdownNow();
    }

    /**
     * Returns true when either an HTTPS email API key (Brevo/Resend) or real SMTP credentials are configured.
     */
    public boolean isMailConfigured() {
        return isBrevoConfigured() || isResendConfigured() || isSmtpConfigured();
    }

    private boolean isBrevoConfigured() {
        return brevoApiKey != null && !brevoApiKey.isBlank();
    }

    private boolean isResendConfigured() {
        return resendApiKey != null && !resendApiKey.isBlank();
    }

    private boolean isSmtpConfigured() {
        return mailUsername != null
                && !mailUsername.isBlank()
                && !PLACEHOLDER_EMAIL.equalsIgnoreCase(mailUsername.trim())
                && mailPassword != null
                && !mailPassword.isBlank()
                && !PLACEHOLDER_PASSWORD.equals(mailPassword.trim());
    }

    /**
     * Convenience wrapper that returns true if the OTP email was accepted by the configured provider within the deadline.
     */
    public boolean sendOTPEmail(String toEmail, String otpCode, int expirySeconds) {
        return sendOTPEmailWithDeadline(toEmail, otpCode, expirySeconds).sent();
    }

    /**
     * Sends a high-priority OTP email via Brevo HTTPS API, Resend HTTPS API, or SMTP,
     * with fast retries strictly bounded by the configured deadline (<= 50s).
     */
    public DeliveryResult sendOTPEmailWithDeadline(String toEmail, String otpCode, int expirySeconds) {
        return sendScopedOtpWithDeadline(
                toEmail,
                otpCode,
                expirySeconds,
                "Your CampusFind Password Reset Code",
                "Password Reset Code",
                "We received a request to reset your CampusFind password. Enter the verification code below to continue:",
                "We received a request to reset your CampusFind password.",
                "Didn't request a password reset? You can safely ignore this email—your password will remain unchanged.");
    }

    /**
     * Sends a high-priority 6-digit email verification OTP using the active provider with deadline-bounded retries.
     */
    public DeliveryResult sendEmailVerificationOTPWithDeadline(String toEmail, String otpCode, int expirySeconds) {
        return sendScopedOtpWithDeadline(
                toEmail,
                otpCode,
                expirySeconds,
                "Verify Your CampusFind Email Address",
                "Verify Your Email",
                "Use the 6-digit verification code below to confirm your CampusFind email address:",
                "Use the verification code below to confirm your CampusFind email address.",
                "If you did not request email verification, you can safely ignore this message.");
    }

    private DeliveryResult sendScopedOtpWithDeadline(
            String toEmail,
            String otpCode,
            int expirySeconds,
            String subject,
            String heading,
            String introHtml,
            String introText,
            String disclaimer) {
        if (!isMailConfigured()) {
            log.warn("OTP email skipped because no mail provider is configured");
            return DeliveryResult.failure(
                    FailureReason.NOT_CONFIGURED,
                    0L,
                    "Email delivery is not configured yet. Set BREVO_API_KEY (recommended over HTTPS port 443), RESEND_API_KEY, or SMTP credentials (EMAIL_USERNAME + 16-character Gmail App Password EMAIL_PASSWORD) and restart the backend.");
        }

        String expiryLabel = formatExpiry(expirySeconds);
        String plainText = buildOTPEmailContent(otpCode, expiryLabel, introText, disclaimer);
        String htmlContent = buildOTPEmailHtml(otpCode, expiryLabel, heading, introHtml, disclaimer);

        if (isBrevoConfigured()) {
            return sendViaBrevoWithDeadline(toEmail, subject, plainText, htmlContent, true);
        }
        if (isResendConfigured()) {
            return sendViaResendWithDeadline(toEmail, subject, plainText, htmlContent, true);
        }
        return sendViaSmtpWithDeadline(toEmail, subject, plainText, htmlContent);
    }

    /**
     * Send password reset link email to user (HTML + plain-text fallback).
     */
    public boolean sendPasswordResetEmail(String toEmail, String resetLink) {
        if (!isMailConfigured()) {
            log.warn("Password reset email skipped because no mail provider is configured");
            return false;
        }
        String subject = "Reset Your CampusFind Password";
        String plainText = buildPasswordResetEmailContent(resetLink);
        String htmlContent = buildPasswordResetEmailHtml(resetLink);

        if (isBrevoConfigured()) {
            return sendViaBrevoWithDeadline(toEmail, subject, plainText, htmlContent, false).sent();
        }
        if (isResendConfigured()) {
            return sendViaResendWithDeadline(toEmail, subject, plainText, htmlContent, false).sent();
        }
        return sendMultipartSmtpEmail(toEmail, subject, plainText, htmlContent, "password reset");
    }

    /**
     * Send welcome email to new user.
     */
    public void sendWelcomeEmail(String toEmail, String userName) {
        if (!isMailConfigured()) {
            log.warn("Welcome email skipped because no mail provider is configured");
            return;
        }
        String safeName = (userName == null || userName.isBlank()) ? "Campus Member" : userName.trim();
        String subject = "Welcome to CampusFind!";
        String plainText = buildWelcomeEmailContent(safeName);
        String htmlContent = buildWelcomeEmailHtml(safeName);

        if (isBrevoConfigured()) {
            sendViaBrevoWithDeadline(toEmail, subject, plainText, htmlContent, false);
        } else if (isResendConfigured()) {
            sendViaResendWithDeadline(toEmail, subject, plainText, htmlContent, false);
        } else {
            sendMultipartSmtpEmail(toEmail, subject, plainText, htmlContent, "welcome");
        }
    }

    /**
     * Dispatches a welcome email asynchronously so registration never blocks on mail I/O.
     */
    public void sendWelcomeEmailAsync(String toEmail, String userName) {
        if (!isMailConfigured() || toEmail == null || toEmail.isBlank()) {
            return;
        }
        submitBackgroundMail(() -> sendWelcomeEmail(toEmail, userName), "welcome");
    }

    /**
     * Dispatches a transactional notification email asynchronously (claims, handovers, reviews, messages).
     */
    public void sendNotificationEmailAsync(String toEmail, String title, String message) {
        if (!isMailConfigured() || toEmail == null || toEmail.isBlank()) {
            return;
        }
        String safeTitle = (title == null || title.isBlank()) ? "CampusFind Update" : title.trim();
        String safeMessage = (message == null || message.isBlank()) ? "You have a new update on CampusFind." : message.trim();
        String subject = "CampusFind: " + safeTitle;
        String plainText = "Hello,\n\n" + safeTitle + "\n\n" + safeMessage
                + "\n\nSign in to CampusFind to view details.\n\n— CampusFind Team\nBahir Dar University — Polytechnic Campus";
        String htmlContent = buildNotificationEmailHtml(safeTitle, safeMessage);
        submitBackgroundMail(() -> {
            if (isBrevoConfigured()) {
                sendViaBrevoWithDeadline(toEmail, subject, plainText, htmlContent, false);
            } else if (isResendConfigured()) {
                sendViaResendWithDeadline(toEmail, subject, plainText, htmlContent, false);
            } else {
                sendMultipartSmtpEmail(toEmail, subject, plainText, htmlContent, "notification");
            }
        }, "notification");
    }

    private void submitBackgroundMail(Runnable task, String mailKind) {
        try {
            backgroundMailExecutor.execute(() -> {
                try {
                    task.run();
                } catch (Exception ex) {
                    log.warn("Background {} email failed: {}", mailKind, ex.getMessage());
                }
            });
        } catch (Exception ex) {
            log.warn("Could not enqueue background {} email: {}", mailKind, ex.getMessage());
        }
    }

    private DeliveryResult sendViaBrevoWithDeadline(
            String toEmail,
            String subject,
            String plainText,
            String htmlContent,
            boolean urgent) {
        String senderEmail = resolveConfiguredSenderAddress();
        if (senderEmail == null) {
            log.error("BREVO_API_KEY is set, but no sender email is configured. Set EMAIL_FROM (or EMAIL_USERNAME) to your verified Brevo sender email.");
            return DeliveryResult.failure(
                    FailureReason.NOT_CONFIGURED,
                    0L,
                    "Brevo sender email is missing. Set EMAIL_FROM (or EMAIL_USERNAME) to your verified Brevo sender email and restart the backend.");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sender", Map.of("name", SENDER_DISPLAY_NAME, "email", senderEmail));
        payload.put("to", List.of(Map.of("email", toEmail)));
        payload.put("subject", subject);
        payload.put("htmlContent", htmlContent);
        payload.put("textContent", plainText);
        if (urgent) {
            payload.put("headers", URGENT_HEADERS);
        }

        return sendJsonApiWithDeadline(
                "Brevo",
                BREVO_SEND_URI,
                "api-key",
                brevoApiKey.trim(),
                payload);
    }

    private DeliveryResult sendViaResendWithDeadline(
            String toEmail,
            String subject,
            String plainText,
            String htmlContent,
            boolean urgent) {
        String configuredFrom = (fromEmail != null && !fromEmail.isBlank())
                ? fromEmail.trim()
                : RESEND_DEFAULT_FROM;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("from", SENDER_DISPLAY_NAME + " <" + configuredFrom + ">");
        payload.put("to", List.of(toEmail));
        payload.put("subject", subject);
        payload.put("html", htmlContent);
        payload.put("text", plainText);
        if (urgent) {
            payload.put("headers", URGENT_HEADERS);
        }

        return sendJsonApiWithDeadline(
                "Resend",
                RESEND_SEND_URI,
                "Authorization",
                "Bearer " + resendApiKey.trim(),
                payload);
    }

    private DeliveryResult sendJsonApiWithDeadline(
            String providerName,
            URI endpoint,
            String authHeaderName,
            String authHeaderValue,
            Map<String, Object> payload) {
        final String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            log.error("Failed to serialize {} email payload: {}", providerName, ex.getMessage());
            return DeliveryResult.failure(
                    FailureReason.SEND_FAILED,
                    0L,
                    "Could not prepare the verification email. Please try again.");
        }

        long startNanos = System.nanoTime();
        long deadlineNanos = startNanos + TimeUnit.MILLISECONDS.toNanos(otpDeliveryDeadlineMs);

        for (int attempt = 1; attempt <= MAX_OTP_SEND_ATTEMPTS; attempt++) {
            long remainingMs = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime());
            if (remainingMs <= 0L) {
                long elapsedMs = elapsedMillis(startNanos);
                log.error("{} email delivery exceeded the {}ms deadline (elapsed={}ms)", providerName, otpDeliveryDeadlineMs, elapsedMs);
                return DeliveryResult.failure(
                        FailureReason.TIMEOUT,
                        elapsedMs,
                        "Email delivery exceeded the 50-second limit. Please try again.");
            }

            long requestTimeoutMs = Math.max(1_000L, Math.min(remainingMs, 12_000L));
            HttpRequest request = HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofMillis(requestTimeoutMs))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header(authHeaderName, authHeaderValue)
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                    .build();

            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int status = response.statusCode();
                long elapsedMs = elapsedMillis(startNanos);

                if (status >= 200 && status < 300) {
                    log.info("CampusFind email accepted by {} HTTPS API in {}ms (attempt {}, HTTP {})", providerName, elapsedMs, attempt, status);
                    return DeliveryResult.success(elapsedMs);
                }

                String providerDetail = extractProviderErrorMessage(response.body());
                if (status == 401 || status == 403) {
                    log.error("{} rejected email request with HTTP {}: {}", providerName, status, providerDetail);
                    String message = providerDetail != null
                            ? providerName + " rejected the request: " + providerDetail
                            : providerName + " API authentication failed. Verify your API key and sender address, then restart the backend.";
                    return DeliveryResult.failure(FailureReason.AUTH_FAILED, elapsedMs, message);
                }

                boolean retryable = status == 429 || status >= 500;
                if (!retryable) {
                    log.error("{} returned HTTP {}: {}", providerName, status, providerDetail);
                    String message = providerDetail != null
                            ? providerName + " could not send the email: " + providerDetail
                            : "Could not send the verification email (" + providerName + " HTTP " + status + ").";
                    return DeliveryResult.failure(FailureReason.SEND_FAILED, elapsedMs, message);
                }

                if (!waitForRetryOrFail(providerName, attempt, startNanos, deadlineNanos, "HTTP " + status)) {
                    return DeliveryResult.failure(
                            FailureReason.SEND_FAILED,
                            elapsedMillis(startNanos),
                            providerName + " is temporarily unavailable (HTTP " + status + "). Please try again.");
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return DeliveryResult.failure(
                        FailureReason.SEND_FAILED,
                        elapsedMillis(startNanos),
                        "Email delivery was interrupted. Please try again.");
            } catch (HttpTimeoutException ex) {
                if (!waitForRetryOrFail(providerName, attempt, startNanos, deadlineNanos, "request timeout")) {
                    return DeliveryResult.failure(
                            FailureReason.TIMEOUT,
                            elapsedMillis(startNanos),
                            "The email service took too long to respond. Please try again.");
                }
            } catch (Exception ex) {
                if (hasCause(ex, UnknownHostException.class)
                        || hasCause(ex, ConnectException.class)
                        || hasCause(ex, NoRouteToHostException.class)) {
                    long elapsedMs = elapsedMillis(startNanos);
                    log.error("Cannot reach {} HTTPS API ({}): {}", providerName, endpoint, ex.getMessage());
                    return DeliveryResult.failure(
                            FailureReason.CONNECTION_BLOCKED,
                            elapsedMs,
                            "Cannot reach " + providerName + " email API over HTTPS (port 443). Please check your internet connection.");
                }
                if (!waitForRetryOrFail(providerName, attempt, startNanos, deadlineNanos, ex.getMessage())) {
                    return DeliveryResult.failure(
                            FailureReason.SEND_FAILED,
                            elapsedMillis(startNanos),
                            "We couldn't send the verification email right now. Please try again.");
                }
            }
        }

        return DeliveryResult.failure(
                FailureReason.SEND_FAILED,
                elapsedMillis(startNanos),
                "We couldn't send the verification email right now. Please try again.");
    }

    private DeliveryResult sendViaSmtpWithDeadline(
            String toEmail,
            String subject,
            String plainText,
            String htmlContent) {
        long startNanos = System.nanoTime();
        long deadlineNanos = startNanos + TimeUnit.MILLISECONDS.toNanos(otpDeliveryDeadlineMs);

        for (int attempt = 1; attempt <= MAX_OTP_SEND_ATTEMPTS; attempt++) {
            long remainingMs = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime());
            if (remainingMs <= 0L) {
                long elapsedMs = elapsedMillis(startNanos);
                log.error("OTP email delivery exceeded the {}ms deadline (elapsed={}ms)", otpDeliveryDeadlineMs, elapsedMs);
                return DeliveryResult.failure(
                        FailureReason.TIMEOUT,
                        elapsedMs,
                        "Email delivery exceeded the 50-second limit. Please check your network and try again.");
            }

            Future<Boolean> future = otpMailExecutor.submit(() -> {
                MimeMessage mimeMessage = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(
                        mimeMessage, true, StandardCharsets.UTF_8.name());
                helper.setFrom(new InternetAddress(resolveSenderAddress(), SENDER_DISPLAY_NAME, StandardCharsets.UTF_8.name()));
                helper.setTo(toEmail);
                helper.setSubject(subject);
                helper.setText(plainText, htmlContent);

                // Mark transactional OTP mail as urgent/high priority so mail servers avoid deferring it.
                mimeMessage.setSentDate(new Date());
                for (Map.Entry<String, String> header : URGENT_HEADERS.entrySet()) {
                    mimeMessage.setHeader(header.getKey(), header.getValue());
                }

                mailSender.send(mimeMessage);
                return true;
            });

            try {
                future.get(remainingMs, TimeUnit.MILLISECONDS);
                long elapsedMs = elapsedMillis(startNanos);
                log.info("CampusFind OTP email handed to SMTP in {}ms (attempt {})", elapsedMs, attempt);
                return DeliveryResult.success(elapsedMs);
            } catch (TimeoutException ex) {
                future.cancel(true);
                long elapsedMs = elapsedMillis(startNanos);
                log.error("OTP email delivery timed out after {}ms (deadline={}ms)", elapsedMs, otpDeliveryDeadlineMs);
                return DeliveryResult.failure(
                        FailureReason.TIMEOUT,
                        elapsedMs,
                        "Email delivery exceeded the 50-second limit. Please check your network and try again.");
            } catch (InterruptedException ex) {
                future.cancel(true);
                Thread.currentThread().interrupt();
                return DeliveryResult.failure(
                        FailureReason.SEND_FAILED,
                        elapsedMillis(startNanos),
                        "Email delivery was interrupted. Please try again.");
            } catch (Exception ex) {
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                long elapsedMs = elapsedMillis(startNanos);

                if (hasCause(cause, AuthenticationFailedException.class)) {
                    log.error("SMTP authentication failed for {}:{}. Verify EMAIL_USERNAME and your 16-character Gmail App Password (EMAIL_PASSWORD).", mailHost, mailPort);
                    return DeliveryResult.failure(
                            FailureReason.AUTH_FAILED,
                            elapsedMs,
                            "Email server authentication failed. Verify EMAIL_USERNAME and your 16-character Gmail App Password (EMAIL_PASSWORD), then restart the backend.");
                }

                if (hasCause(cause, ConnectException.class)
                        || hasCause(cause, NoRouteToHostException.class)
                        || hasCause(cause, UnknownHostException.class)) {
                    log.error("Cannot reach SMTP server {}:{} ({}). Outbound SMTP is blocked; configure BREVO_API_KEY or RESEND_API_KEY to send over HTTPS port 443.", mailHost, mailPort, cause.getMessage());
                    return DeliveryResult.failure(
                            FailureReason.CONNECTION_BLOCKED,
                            elapsedMs,
                            "Cannot reach " + mailHost + ":" + mailPort + " (outbound SMTP is blocked on this network). Switch network/VPN or set BREVO_API_KEY to send emails over HTTPS port 443.");
                }

                if (!waitForRetryOrFail("SMTP", attempt, startNanos, deadlineNanos, cause.getMessage())) {
                    if (hasCause(cause, SocketTimeoutException.class)) {
                        log.error("OTP email socket timeout after {}ms (attempt {}): {}", elapsedMs, attempt, cause.getMessage());
                        return DeliveryResult.failure(
                                FailureReason.TIMEOUT,
                                elapsedMs,
                                "The email server took too long to respond. Please try again.");
                    }
                    log.error("CampusFind OTP email failed after {}ms (attempt {}): {}", elapsedMs, attempt, cause.getMessage(), cause);
                    return DeliveryResult.failure(
                            FailureReason.SEND_FAILED,
                            elapsedMs,
                            "We couldn't send the verification email right now. Please try again in a moment.");
                }
            }
        }

        return DeliveryResult.failure(
                FailureReason.SEND_FAILED,
                elapsedMillis(startNanos),
                "We couldn't send the verification email right now. Please try again.");
    }

    private boolean waitForRetryOrFail(
            String providerName,
            int attempt,
            long startNanos,
            long deadlineNanos,
            String reason) {
        if (attempt >= MAX_OTP_SEND_ATTEMPTS) {
            return false;
        }
        long backoffMs = attempt == 1 ? 500L : 1_500L;
        long timeLeftMs = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime());
        if (timeLeftMs <= backoffMs + 1_000L) {
            return false;
        }
        log.warn("{} OTP email attempt {} failed ({}); retrying in {}ms", providerName, attempt, reason, backoffMs);
        try {
            Thread.sleep(backoffMs);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("{} OTP retry interrupted after {}ms", providerName, elapsedMillis(startNanos));
            return false;
        }
    }

    private boolean sendMultipartSmtpEmail(
            String toEmail,
            String subject,
            String plainText,
            String htmlContent,
            String emailType) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage, true, StandardCharsets.UTF_8.name());

            helper.setFrom(new InternetAddress(resolveSenderAddress(), SENDER_DISPLAY_NAME, StandardCharsets.UTF_8.name()));
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(plainText, htmlContent);
            mimeMessage.setSentDate(new Date());

            mailSender.send(mimeMessage);
            log.info("CampusFind {} email sent successfully", emailType);
            return true;
        } catch (Exception ex) {
            if (hasCause(ex, AuthenticationFailedException.class)) {
                log.error("SMTP authentication failed when sending {} email. Verify EMAIL_USERNAME and your 16-character Gmail App Password (EMAIL_PASSWORD).", emailType);
            } else {
                log.error("CampusFind {} email could not be sent: {}", emailType, ex.getMessage(), ex);
            }
            return false;
        }
    }

    private String resolveConfiguredSenderAddress() {
        if (fromEmail != null && !fromEmail.isBlank()) {
            return fromEmail.trim();
        }
        if (mailUsername != null
                && !mailUsername.isBlank()
                && !PLACEHOLDER_EMAIL.equalsIgnoreCase(mailUsername.trim())) {
            return mailUsername.trim();
        }
        return null;
    }

    private String resolveSenderAddress() {
        String configured = resolveConfiguredSenderAddress();
        return configured != null ? configured : mailUsername.trim();
    }

    private String extractProviderErrorMessage(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode messageNode = root.get("message");
            if (messageNode != null && messageNode.isTextual() && !messageNode.asText().isBlank()) {
                String msg = messageNode.asText().trim();
                return msg.length() > 180 ? msg.substring(0, 180) + "..." : msg;
            }
        } catch (Exception ignored) {
            // Non-JSON error body; fall back to generic status message.
        }
        return null;
    }

    private long elapsedMillis(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(Math.max(0L, System.nanoTime() - startNanos));
    }

    private boolean hasCause(Throwable error, Class<? extends Throwable> type) {
        Throwable current = error;
        while (current != null) {
            if (type.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String formatExpiry(int expirySeconds) {
        if (expirySeconds >= 60 && expirySeconds % 60 == 0) {
            int minutes = expirySeconds / 60;
            return minutes == 1 ? "1 minute" : minutes + " minutes";
        }
        return expirySeconds == 1 ? "1 second" : expirySeconds + " seconds";
    }

    private String buildOTPEmailContent(String otpCode, String expiryLabel, String intro, String disclaimer) {
        return "Hello,\n\n"
                + intro + "\n\n"
                + "Your 6-digit verification code is:\n\n"
                + "    " + otpCode + "\n\n"
                + "This code expires in " + expiryLabel + " and can only be used once.\n\n"
                + "Security tips:\n"
                + "- Never share this code with anyone, including CampusFind staff.\n"
                + "- You have up to 3 attempts to enter the correct code.\n"
                + "- " + disclaimer + "\n\n"
                + "Best regards,\n"
                + "CampusFind Team\n"
                + "Bahir Dar University — Polytechnic Campus\n\n"
                + "This is an automated message. Please do not reply.";
    }

    private String buildOTPEmailHtml(
            String otpCode, String expiryLabel, String heading, String intro, String disclaimer) {
        String spacedCode = HtmlUtils.htmlEscape(otpCode);
        String safeExpiry = HtmlUtils.htmlEscape(expiryLabel);
        String safeHeading = HtmlUtils.htmlEscape(heading);
        String safeIntro = HtmlUtils.htmlEscape(intro);
        String safeDisclaimer = HtmlUtils.htmlEscape(disclaimer);
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0"></head>
                <body style="margin:0;padding:0;background-color:#f1f5fb;font-family:'Segoe UI',Arial,sans-serif;color:#0f2744;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:520px;background:#ffffff;border:1px solid #dbe4f0;border-radius:12px;overflow:hidden;box-shadow:0 8px 24px rgba(15,39,68,0.06);">
                          <tr>
                            <td style="background:#0a468c;padding:24px 32px;border-bottom:4px solid #f5bc1c;">
                              <div style="font-size:11px;letter-spacing:1.4px;text-transform:uppercase;color:#d6e6fa;font-weight:600;">Bahir Dar University &bull; Polytechnic Campus</div>
                              <div style="font-size:20px;font-weight:700;color:#ffffff;margin-top:4px;">CampusFind</div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:32px;">
                              <h1 style="margin:0 0 12px;font-size:22px;font-weight:700;color:#0f2744;">%s</h1>
                              <p style="margin:0 0 24px;font-size:14px;line-height:1.6;color:#5a6e85;">%s</p>
                              <div style="background:#f4f8fd;border:1px solid #c5d9f0;border-radius:10px;padding:20px;text-align:center;margin:0 0 24px;">
                                <div style="font-family:'Courier New',monospace;font-size:34px;font-weight:700;letter-spacing:8px;color:#0a468c;padding-left:8px;">%s</div>
                                <div style="font-size:12px;color:#5a6e85;margin-top:10px;">Expires in <strong>%s</strong> &bull; Single use only</div>
                              </div>
                              <p style="margin:0 0 16px;font-size:13px;line-height:1.6;color:#5a6e85;">
                                For your security, never share this code with anyone. You have up to <strong>3 attempts</strong> to enter it correctly.
                              </p>
                              <p style="margin:0;font-size:13px;line-height:1.6;color:#5a6e85;">%s</p>
                            </td>
                          </tr>
                          <tr>
                            <td style="background:#f8fafd;border-top:1px solid #e6edf5;padding:18px 32px;font-size:12px;color:#64788e;">
                              CampusFind &mdash; BDU Lost and Found Management System<br>
                              This is an automated message. Please do not reply.
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(safeHeading, safeIntro, spacedCode, safeExpiry, safeDisclaimer);
    }

    private String buildNotificationEmailHtml(String title, String message) {
        String safeTitle = HtmlUtils.htmlEscape(title);
        String safeMessage = HtmlUtils.htmlEscape(message);
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0"></head>
                <body style="margin:0;padding:0;background-color:#f1f5fb;font-family:'Segoe UI',Arial,sans-serif;color:#0f2744;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:520px;background:#ffffff;border:1px solid #dbe4f0;border-radius:12px;overflow:hidden;box-shadow:0 8px 24px rgba(15,39,68,0.06);">
                          <tr>
                            <td style="background:#0a468c;padding:24px 32px;border-bottom:4px solid #f5bc1c;">
                              <div style="font-size:11px;letter-spacing:1.4px;text-transform:uppercase;color:#d6e6fa;font-weight:600;">Bahir Dar University &bull; Polytechnic Campus</div>
                              <div style="font-size:20px;font-weight:700;color:#ffffff;margin-top:4px;">CampusFind Notification</div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:32px;">
                              <h1 style="margin:0 0 12px;font-size:20px;font-weight:700;color:#0f2744;">%s</h1>
                              <p style="margin:0 0 20px;font-size:14px;line-height:1.6;color:#475569;">%s</p>
                              <p style="margin:0;font-size:12px;color:#64788e;">Sign in to CampusFind to view full details and take action.</p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(safeTitle, safeMessage);
    }

    private String buildPasswordResetEmailContent(String resetLink) {
        return "Hello,\n\n"
                + "We received a request to reset your CampusFind password.\n\n"
                + "Open the link below to set a new password:\n\n"
                + resetLink + "\n\n"
                + "This link will expire in 15 minutes and can only be used once.\n\n"
                + "If you didn't request this password reset, please ignore this email.\n\n"
                + "Best regards,\n"
                + "CampusFind Team\n"
                + "Bahir Dar University — Polytechnic Campus\n\n"
                + "This is an automated message. Please do not reply.";
    }

    private String buildPasswordResetEmailHtml(String resetLink) {
        String safeLink = HtmlUtils.htmlEscape(resetLink);
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0"></head>
                <body style="margin:0;padding:0;background-color:#f1f5fb;font-family:'Segoe UI',Arial,sans-serif;color:#0f2744;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:520px;background:#ffffff;border:1px solid #dbe4f0;border-radius:12px;overflow:hidden;box-shadow:0 8px 24px rgba(15,39,68,0.06);">
                          <tr>
                            <td style="background:#0a468c;padding:24px 32px;border-bottom:4px solid #f5bc1c;">
                              <div style="font-size:11px;letter-spacing:1.4px;text-transform:uppercase;color:#d6e6fa;font-weight:600;">Bahir Dar University &bull; Polytechnic Campus</div>
                              <div style="font-size:20px;font-weight:700;color:#ffffff;margin-top:4px;">CampusFind</div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:32px;">
                              <h1 style="margin:0 0 12px;font-size:22px;font-weight:700;color:#0f2744;">Reset Your Password</h1>
                              <p style="margin:0 0 24px;font-size:14px;line-height:1.6;color:#5a6e85;">
                                We received a request to reset your CampusFind password. Click the button below to choose a new password:
                              </p>
                              <div style="text-align:center;margin:0 0 24px;">
                                <a href="%s" style="display:inline-block;background:#0a468c;color:#ffffff;text-decoration:none;font-size:14px;font-weight:600;padding:14px 28px;border-radius:8px;">Reset Password</a>
                              </div>
                              <p style="margin:0 0 12px;font-size:12px;line-height:1.5;color:#64788e;">
                                Or copy and paste this link into your browser:<br>
                                <a href="%s" style="color:#1672c6;word-break:break-all;">%s</a>
                              </p>
                              <p style="margin:16px 0 0;font-size:13px;line-height:1.6;color:#5a6e85;">
                                This link expires in <strong>15 minutes</strong>. If you didn't request this, you can safely ignore this email.
                              </p>
                            </td>
                          </tr>
                          <tr>
                            <td style="background:#f8fafd;border-top:1px solid #e6edf5;padding:18px 32px;font-size:12px;color:#64788e;">
                              CampusFind &mdash; BDU Lost and Found Management System<br>
                              This is an automated message. Please do not reply.
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(safeLink, safeLink, safeLink);
    }

    private String buildWelcomeEmailContent(String userName) {
        return "Hello " + userName + ",\n\n"
                + "Welcome to CampusFind — Bahir Dar University Lost and Found System!\n\n"
                + "Your account has been created successfully.\n\n"
                + "Best regards,\n"
                + "CampusFind Team\n"
                + "Bahir Dar University — Polytechnic Campus";
    }

    private String buildWelcomeEmailHtml(String userName) {
        String safeName = HtmlUtils.htmlEscape(userName);
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0"></head>
                <body style="margin:0;padding:0;background-color:#f1f5fb;font-family:'Segoe UI',Arial,sans-serif;color:#0f2744;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:520px;background:#ffffff;border:1px solid #dbe4f0;border-radius:12px;overflow:hidden;">
                          <tr>
                            <td style="background:#0a468c;padding:24px 32px;border-bottom:4px solid #f5bc1c;">
                              <div style="font-size:20px;font-weight:700;color:#ffffff;">Welcome to CampusFind</div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:32px;font-size:14px;line-height:1.6;color:#5a6e85;">
                              <p style="margin:0 0 12px;color:#0f2744;">Hello <strong>%s</strong>,</p>
                              <p style="margin:0;">Your CampusFind account has been created successfully. You can now report lost items, browse found items, and submit ownership claims.</p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(safeName);
    }

    public enum FailureReason {
        NONE,
        NOT_CONFIGURED,
        AUTH_FAILED,
        CONNECTION_BLOCKED,
        TIMEOUT,
        SEND_FAILED
    }

    public record DeliveryResult(
            boolean sent,
            FailureReason reason,
            long elapsedMs,
            String message) {

        public static DeliveryResult success(long elapsedMs) {
            return new DeliveryResult(true, FailureReason.NONE, elapsedMs, "Sent");
        }

        public static DeliveryResult failure(FailureReason reason, long elapsedMs, String message) {
            return new DeliveryResult(false, reason, elapsedMs, message);
        }
    }
}
