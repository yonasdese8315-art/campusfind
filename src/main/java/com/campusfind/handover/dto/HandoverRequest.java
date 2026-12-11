package com.campusfind.handover.dto;

import com.campusfind.handover.entity.HandoverType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Request for recording an item received by or released from an office. */
public record HandoverRequest(
        @NotNull(message = "Report public ID is required")
        UUID reportPublicId,
        UUID claimPublicId,
        @NotNull(message = "Office ID is required")
        Integer officeId,
        @NotNull(message = "Handover type is required")
        HandoverType handoverType,
        @NotBlank(message = "Giver name is required")
        @Size(max = 120)
        String giverName,
        @NotBlank(message = "Recipient name is required")
        @Size(max = 120)
        String recipientName,
        boolean identityVerified,
        @Size(max = 1000)
        String notes
) {
}
