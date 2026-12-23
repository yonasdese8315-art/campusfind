package com.campusfind.claim.repository;

import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.item.entity.ItemStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimRepository extends JpaRepository<Claim, Integer> {

    Optional<Claim> findByPublicId(UUID publicId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Claim c where c.publicId = :publicId")
    Optional<Claim> findByPublicIdForUpdate(@Param("publicId") UUID publicId);

    @Query("select c.report.publicId from Claim c where c.publicId = :publicId")
    Optional<UUID> findReportPublicIdByPublicId(@Param("publicId") UUID claimPublicId);

    Optional<Claim> findByPublicIdAndClaimant_UserId(UUID publicId, Integer claimantUserId);

    List<Claim> findByClaimant_UserIdOrderByCreatedAtDesc(Integer claimantUserId);

    List<Claim> findByReport_ReportIdOrderByCreatedAtDesc(Integer reportId);

    List<Claim> findByReport_ReportIdAndStatusAndClaimIdNotOrderByCreatedAtAsc(
            Integer reportId,
            ClaimStatus status,
            Integer claimId
    );

    List<Claim> findByReport_ReportIdAndStatusInAndClaimIdNotOrderByCreatedAtAsc(
            Integer reportId, Collection<ClaimStatus> statuses, Integer claimId);

    List<Claim> findByReport_ReportIdAndStatusInOrderByCreatedAtAsc(
            Integer reportId, Collection<ClaimStatus> statuses);

    List<Claim> findByReport_ReportIdAndStatusOrderByCreatedAtAsc(Integer reportId, ClaimStatus status);

    List<Claim> findByStatusOrderByCreatedAtAsc(ClaimStatus status);

    List<Claim> findByStatusAndAssignedOfficerIsNullOrderByCreatedAtAsc(ClaimStatus status);

    List<Claim> findAllByOrderByCreatedAtDesc();

    List<Claim> findByAssignedOfficer_UserIdAndStatusInOrderByCreatedAtAsc(
            Integer officerUserId, Collection<ClaimStatus> statuses);

    List<Claim> findTop20ByStatusInOrderByCreatedAtAsc(Collection<ClaimStatus> statuses);

    List<Claim> findByStatusAndReport_StatusOrderByCreatedAtAsc(ClaimStatus status, ItemStatus reportStatus);

    long countByStatus(ClaimStatus status);

    long countByClaimant_UserIdAndStatus(Integer claimantUserId, ClaimStatus status);

    long countByClaimant_UserIdAndStatusIn(Integer claimantUserId, Collection<ClaimStatus> statuses);

    long countByReviewedBy_UserId(Integer reviewerUserId);

    long countByAssignedOfficer_UserIdAndStatusIn(Integer officerUserId, Collection<ClaimStatus> statuses);

    List<Claim> findByStatusInOrderByCreatedAtAsc(Collection<ClaimStatus> statuses);

    boolean existsByReport_ReportIdAndClaimant_UserIdAndStatusIn(
            Integer reportId,
            Integer claimantUserId,
            Collection<ClaimStatus> statuses
    );

    boolean existsByReport_ReportIdAndStatus(Integer reportId, ClaimStatus status);

    long countByReport_ReportIdAndStatus(Integer reportId, ClaimStatus status);

    boolean existsByReport_ReportId(Integer reportId);

    @Query("""
            select c.report.reportId as reportId, c.status as status, count(c) as total
            from Claim c
            where c.report.reportId in :reportIds
            group by c.report.reportId, c.status
            """)
    List<ClaimReportStatusCount> summarizeByReportIds(@Param("reportIds") Collection<Integer> reportIds);
}
