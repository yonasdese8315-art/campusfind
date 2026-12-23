package com.campusfind.common.validation;

import com.campusfind.common.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordValidatorTest {

    @Test
    void validate_shouldAcceptValidPassword() {
        // Valid passwords with letters and numbers
        PasswordValidator.validate("password123");
        PasswordValidator.validate("MyP@ssw0rd");
        PasswordValidator.validate("abcd1234");
        PasswordValidator.validate("Test1234");
        // No exception should be thrown
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "password123",
            "MyP@ssw0rd",
            "abcd1234",
            "Test1234",
            "12345678a",
            "a1234567",
            "LongPassword1234567890123456789012345678901234567890123456789012"
    })
    void isValid_shouldReturnTrueForValidPasswords(String password) {
        assertThat(PasswordValidator.isValid(password)).isTrue();
    }

    @Test
    void validate_shouldRejectPasswordTooShort() {
        assertThatThrownBy(() -> PasswordValidator.validate("pass1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least 8 characters");
    }

    @Test
    void validate_shouldRejectPasswordTooLong() {
        String tooLong = "a1".repeat(40); // 80 characters
        assertThatThrownBy(() -> PasswordValidator.validate(tooLong))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("must not exceed 72 characters");
    }

    @Test
    void validate_shouldRejectPasswordWithoutLetter() {
        assertThatThrownBy(() -> PasswordValidator.validate("12345678"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least one letter");
    }

    @Test
    void validate_shouldRejectPasswordWithoutNumber() {
        assertThatThrownBy(() -> PasswordValidator.validate("abcdEFGH"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least one number");
    }

    @Test
    void validate_shouldRejectNullPassword() {
        assertThatThrownBy(() -> PasswordValidator.validate(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("required");
    }

    @Test
    void validate_shouldRejectEmptyPassword() {
        assertThatThrownBy(() -> PasswordValidator.validate(""))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("required");
    }

    @Test
    void validate_shouldReportMultipleErrors() {
        // Too short, no letter
        assertThatThrownBy(() -> PasswordValidator.validate("123"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least 8 characters")
                .hasMessageContaining("at least one letter");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "short1",      // too short
            "12345678",    // no letter
            "abcdefgh",    // no number
            "",            // empty
    })
    void isValid_shouldReturnFalseForInvalidPasswords(String password) {
        assertThat(PasswordValidator.isValid(password)).isFalse();
    }

    @Test
    void getValidationErrors_shouldReturnEmptyListForValidPassword() {
        List<String> errors = PasswordValidator.getValidationErrors("password123");
        assertThat(errors).isEmpty();
    }

    @Test
    void getValidationErrors_shouldReturnErrorsForInvalidPassword() {
        List<String> errors = PasswordValidator.getValidationErrors("123");
        assertThat(errors).hasSize(2);
        assertThat(errors).anyMatch(e -> e.contains("8 characters"));
        assertThat(errors).anyMatch(e -> e.contains("letter"));
    }

    @Test
    void getValidationErrors_shouldReturnSingleErrorForNull() {
        List<String> errors = PasswordValidator.getValidationErrors(null);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).containsIgnoringCase("required");
    }

    @Test
    void getRequirementsDescription_shouldReturnReadableText() {
        String description = PasswordValidator.getRequirementsDescription();
        assertThat(description).isNotEmpty();
        assertThat(description).containsIgnoringCase("8");
        assertThat(description).containsIgnoringCase("72");
        assertThat(description).containsIgnoringCase("letter");
        assertThat(description).containsIgnoringCase("number");
    }

    @Test
    void validate_shouldAcceptPasswordWithSpecialCharacters() {
        // Should accept passwords with special chars as long as they have letter + number
        PasswordValidator.validate("P@ssw0rd!");
        PasswordValidator.validate("My$ecure1Pass");
        PasswordValidator.validate("Test#123");
    }

    @Test
    void validate_shouldAcceptPasswordWithUpperAndLowerCase() {
        PasswordValidator.validate("Password1");
        PasswordValidator.validate("UPPERCASE1");
        PasswordValidator.validate("lowercase1");
    }

    @Test
    void validate_shouldAcceptPasswordAtBoundaries() {
        // Exactly 8 characters
        PasswordValidator.validate("abcd1234");
        
        // Exactly 72 characters
        String exactly72 = "a1234567".repeat(9); // 72 characters
        PasswordValidator.validate(exactly72);
    }
}
