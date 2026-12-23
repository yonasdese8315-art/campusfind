package com.campusfind.conversation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateConversationRequest(
        UUID claimId,
        UUID itemReportId,
        @NotBlank @Size(max = 4000) String message
) { }
