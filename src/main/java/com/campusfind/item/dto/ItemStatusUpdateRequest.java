package com.campusfind.item.dto;

import com.campusfind.item.entity.ItemStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ItemStatusUpdateRequest(
        @NotNull ItemStatus status,
        @Size(max = 500) String reason
) {
}
