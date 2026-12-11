package com.campusfind.claim.repository;

import com.campusfind.claim.entity.ClaimEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClaimEvidenceRepository extends JpaRepository<ClaimEvidence, Integer> {

    List<ClaimEvidence> findByClaim_ClaimIdOrderByUploadedAtDesc(Integer claimId);

    Optional<ClaimEvidence> findByEvidenceIdAndClaim_ClaimId(Integer evidenceId, Integer claimId);

    boolean existsByEvidenceIdAndClaim_ClaimId(Integer evidenceId, Integer claimId);
}
