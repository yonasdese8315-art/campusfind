package com.campusfind.claim.repository;

import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimRepository extends JpaRepository<Claim, Integer> {

    Optional<Claim> findByPublicId(UUID publicId);

    Optional<Claim> findByPublicIdAndClaimant_UserId(UUID publicId, Integer claimantUserId);

    List<Claim> findByClaimant_UserIdOrderByCreatedAtDesc(Integer claimantUserId);

    List<Claim> findByReport_ReportIdOrderByCreatedAtDesc(Integer reportId);

    List<Claim> findByStatusOrderByCreatedAtAsc(ClaimStatus status);

    List<Claim> findByStatusInOrderByCreatedAtAsc(Collection<ClaimStatus> statuses);

    boolean existsByReport_ReportIdAndClaimant_UserIdAndStatusIn(
            Integer reportId,
            Integer claimantUserId,
            Collection<ClaimStatus> statuses
    );

    boolean existsByReport_ReportIdAndStatus(Integer reportId, ClaimStatus status);
}
