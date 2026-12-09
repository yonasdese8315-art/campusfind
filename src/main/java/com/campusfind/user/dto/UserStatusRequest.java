package com.campusfind.user.dto;

import com.campusfind.user.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record UserStatusRequest(
        @NotNull AccountStatus accountStatus
) {
}
