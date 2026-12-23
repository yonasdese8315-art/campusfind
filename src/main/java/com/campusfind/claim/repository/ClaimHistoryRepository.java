package com.campusfind.claim.repository;

import com.campusfind.claim.entity.ClaimHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimHistoryRepository extends JpaRepository<ClaimHistory, Integer> {
    List<ClaimHistory> findByClaim_ClaimIdOrderByCreatedAtAsc(Integer claimId);

    List<ClaimHistory> findByClaim_Claimant_UserIdOrderByCreatedAtDesc(Integer userId);

    List<ClaimHistory> findTop50ByClaim_Claimant_UserIdOrderByCreatedAtDesc(Integer userId);
}
