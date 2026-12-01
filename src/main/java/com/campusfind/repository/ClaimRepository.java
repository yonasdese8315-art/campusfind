package com.campusfind.repository;

import com.campusfind.entity.Claim;
import com.campusfind.enums.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Integer> {
    List<Claim> findByClaimantUserIdOrderByCreatedAtDesc(Integer userId);
    List<Claim> findByReportReportId(Integer reportId);
    List<Claim> findByStatus(ClaimStatus status);
}