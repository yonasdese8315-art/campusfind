package com.campusfind.auth.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank 
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters long")
        @Pattern(regexp = "^(?=.*[a-zA-Z])(?=.*\\d).+$", 
                message = "Password must contain at least one letter and one number")
        String password,
        @Size(max = 20) String phone,
        @NotBlank(message = "userType is required") @JsonAlias("affiliation") @Size(max = 20) String userType
) {
}
