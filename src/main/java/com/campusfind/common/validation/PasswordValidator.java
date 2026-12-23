package com.campusfind.common.validation;

import com.campusfind.common.exception.BadRequestException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Validates password strength requirements.
 * Passwords must be at least 8 characters long and contain both a letter and a number.
 */
public class PasswordValidator {
    
    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 72;
    
    // Pattern to check if password contains at least one letter
    private static final Pattern HAS_LETTER = Pattern.compile("[a-zA-Z]");
    
    // Pattern to check if password contains at least one digit
    private static final Pattern HAS_DIGIT = Pattern.compile("\\d");
    
    private PasswordValidator() {
        // Utility class
    }
    
    /**
     * Validates that the password meets strength requirements.
     * 
     * @param password the password to validate
     * @throws BadRequestException if the password does not meet requirements
     */
    public static void validate(String password) {
        List<String> errors = getValidationErrors(password);
        if (!errors.isEmpty()) {
            throw new BadRequestException(String.join(" ", errors));
        }
    }
    
    /**
     * Checks if the password meets all requirements.
     * 
     * @param password the password to check
     * @return true if valid, false otherwise
     */
    public static boolean isValid(String password) {
        return getValidationErrors(password).isEmpty();
    }
    
    /**
     * Returns a list of validation error messages for the given password.
     * 
     * @param password the password to validate
     * @return list of error messages (empty if valid)
     */
    public static List<String> getValidationErrors(String password) {
        List<String> errors = new ArrayList<>();
        
        if (password == null || password.isEmpty()) {
            errors.add("Password is required.");
            return errors;
        }
        
        if (password.length() < MIN_LENGTH) {
            errors.add("Password must be at least " + MIN_LENGTH + " characters long.");
        }
        
        if (password.length() > MAX_LENGTH) {
            errors.add("Password must not exceed " + MAX_LENGTH + " characters.");
        }
        
        if (!HAS_LETTER.matcher(password).find()) {
            errors.add("Password must contain at least one letter.");
        }
        
        if (!HAS_DIGIT.matcher(password).find()) {
            errors.add("Password must contain at least one number.");
        }
        
        return errors;
    }
    
    /**
     * Returns a user-friendly description of password requirements.
     * 
     * @return requirements description
     */
    public static String getRequirementsDescription() {
        return "Password must be " + MIN_LENGTH + "-" + MAX_LENGTH + 
               " characters long and contain at least one letter and one number.";
    }
}
