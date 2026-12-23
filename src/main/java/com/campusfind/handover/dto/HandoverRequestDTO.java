package com.campusfind.handover.dto;

import com.campusfind.handover.entity.HandoverType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record HandoverRequestDTO(

        @NotNull
        UUID reportPublicId,

        UUID claimPublicId,

        @NotNull
        HandoverType handoverType,

        @NotBlank
        @Size(max = 1000)
        String notes

) {
}
