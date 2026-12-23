package com.campusfind.claim.repository;

import com.campusfind.claim.entity.ClaimStatus;

public interface ClaimReportStatusCount {
    Integer getReportId();

    ClaimStatus getStatus();

    long getTotal();
}
