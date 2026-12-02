package com.campusfind.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AccountStatusRequest(
        @NotBlank @Pattern(regexp = "ACTIVE|LOCKED") String accountStatus
) {
}
