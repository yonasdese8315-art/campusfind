package com.campusfind.item.dto;

import com.campusfind.item.entity.ReportReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportReviewRequest(
        @NotNull ReportReviewStatus decision,
        @Size(max = 500) String reason
) {
}
