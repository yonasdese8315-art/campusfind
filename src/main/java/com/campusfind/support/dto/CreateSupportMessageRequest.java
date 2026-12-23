package com.campusfind.support.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSupportMessageRequest(
        @NotBlank @Size(max = 100) String senderName,
        @NotBlank @Email @Size(max = 254) String senderEmail,
        @NotBlank @Size(max = 150) String subject,
        @NotBlank @Size(min = 10, max = 4000) String message,
        @Size(max = 80) String caseReference,
        @Size(max = 200) String website
) {
}
