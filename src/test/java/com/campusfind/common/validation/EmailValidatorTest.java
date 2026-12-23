package com.campusfind.common.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class EmailValidatorTest {

    @InjectMocks
    private EmailValidator emailValidator;

    @Test
    void isValidEmail_shouldReturnFalseForNull() {
        assertThat(emailValidator.isValidEmail(null)).isFalse();
    }

    @Test
    void isValidEmail_shouldReturnFalseForEmpty() {
        assertThat(emailValidator.isValidEmail("")).isFalse();
        assertThat(emailValidator.isValidEmail("   ")).isFalse();
    }

    @Test
    void isValidEmail_shouldReturnFalseForInvalidFormat() {
        assertThat(emailValidator.isValidEmail("notanemail")).isFalse();
        assertThat(emailValidator.isValidEmail("missing@domain")).isFalse();
        assertThat(emailValidator.isValidEmail("@nodomain.com")).isFalse();
        assertThat(emailValidator.isValidEmail("noatsign.com")).isFalse();
    }

    @Test
    void isValidEmail_shouldReturnTrueForWellKnownDomains() {
        // Well-known domains should pass even if DNS lookup fails
        assertThat(emailValidator.isValidEmail("test@gmail.com")).isTrue();
        assertThat(emailValidator.isValidEmail("user@yahoo.com")).isTrue();
        assertThat(emailValidator.isValidEmail("admin@outlook.com")).isTrue();
        assertThat(emailValidator.isValidEmail("contact@hotmail.com")).isTrue();
    }

    @Test
    void isValidEmail_shouldReturnFalseForDisposableDomains() {
        assertThat(emailValidator.isValidEmail("test@tempmail.com")).isFalse();
        assertThat(emailValidator.isValidEmail("user@mailinator.com")).isFalse();
        assertThat(emailValidator.isValidEmail("temp@10minutemail.com")).isFalse();
    }

    @Test
    void isValidEmail_shouldNormalizeEmail() {
        // Should normalize email (lowercase) before validation
        assertThat(emailValidator.isValidEmail("Test@Gmail.com")).isTrue();
        assertThat(emailValidator.isValidEmail("USER@YAHOO.COM")).isTrue();
    }

    @Test
    void validateWithMessage_shouldReturnNullForValidEmail() {
        String result = emailValidator.validateWithMessage("test@gmail.com");
        assertThat(result).isNull();
    }

    @Test
    void validateWithMessage_shouldReturnErrorForNull() {
        String result = emailValidator.validateWithMessage(null);
        assertThat(result).isEqualTo("Email address is required");
    }

    @Test
    void validateWithMessage_shouldReturnErrorForEmpty() {
        String result = emailValidator.validateWithMessage("");
        assertThat(result).isEqualTo("Email address is required");
    }

    @Test
    void validateWithMessage_shouldReturnErrorForInvalidFormat() {
        String result = emailValidator.validateWithMessage("notanemail");
        assertThat(result).isEqualTo("Please enter your correct email");
    }

    @Test
    void validateWithMessage_shouldReturnErrorForDisposableDomain() {
        String result = emailValidator.validateWithMessage("test@tempmail.com");
        assertThat(result).isEqualTo("Disposable email addresses are not allowed");
    }

    @Test
    void validateWithMessage_shouldReturnErrorForNonExistentDomain() {
        String result = emailValidator.validateWithMessage("user@thisisnotarealdomain12345.com");
        assertThat(result).isEqualTo("Please enter your correct email");
    }

    @Test
    void getMXRecords_shouldReturnRecordsForGmail() {
        List<String> mxRecords = emailValidator.getMXRecords("gmail.com");
        // Gmail should have MX records
        assertThat(mxRecords).isNotEmpty();
    }

    @Test
    void getMXRecords_shouldReturnEmptyForInvalidDomain() {
        List<String> mxRecords = emailValidator.getMXRecords("thisisnotarealdomain12345.com");
        assertThat(mxRecords).isEmpty();
    }

    @Test
    void isValidEmail_shouldHandleComplexValidEmails() {
        assertThat(emailValidator.isValidEmail("user.name@gmail.com")).isTrue();
        assertThat(emailValidator.isValidEmail("user+tag@yahoo.com")).isTrue();
        assertThat(emailValidator.isValidEmail("user_name@outlook.com")).isTrue();
        assertThat(emailValidator.isValidEmail("first.last@hotmail.com")).isTrue();
    }

    @Test
    void isValidEmail_shouldRejectEmailsWithMultipleAts() {
        assertThat(emailValidator.isValidEmail("user@@gmail.com")).isFalse();
        assertThat(emailValidator.isValidEmail("user@domain@gmail.com")).isFalse();
    }

    @Test
    void isValidEmail_shouldRejectEmailsWithSpaces() {
        assertThat(emailValidator.isValidEmail("user name@gmail.com")).isFalse();
        assertThat(emailValidator.isValidEmail("user@gmail .com")).isFalse();
    }
}
