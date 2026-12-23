package com.campusfind.support.dto;

import com.campusfind.support.entity.SupportMessageStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateSupportMessageStatusRequest(@NotNull SupportMessageStatus status) {
}
