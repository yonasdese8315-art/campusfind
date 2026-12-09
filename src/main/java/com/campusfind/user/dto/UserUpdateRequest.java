package com.campusfind.user.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank @Size(max = 100) String fullName,
        @Email @Size(max = 254) String email,
        @Size(max = 20) String phone,
        @JsonAlias("affiliation") @Size(max = 20) String userType
) {
}
