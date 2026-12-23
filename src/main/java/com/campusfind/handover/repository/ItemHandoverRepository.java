package com.campusfind.handover.repository;

import com.campusfind.handover.entity.ItemHandover;
import com.campusfind.handover.entity.HandoverType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemHandoverRepository extends JpaRepository<ItemHandover, Integer> {

    List<ItemHandover> findAllByOrderByHandoverDateDesc();

    List<ItemHandover> findTop20ByOrderByHandoverDateDesc();

    List<ItemHandover> findTop10ByOfficer_UserIdOrderByHandoverDateDesc(Integer officerUserId);

    long countByHandoverType(HandoverType handoverType);

    long countByOfficer_UserIdAndHandoverType(Integer officerUserId, HandoverType handoverType);

    Optional<ItemHandover> findByPublicId(UUID publicId);

    List<ItemHandover> findByReport_ReportIdOrderByHandoverDateDesc(Integer reportId);

    List<ItemHandover> findByClaim_ClaimIdOrderByHandoverDateDesc(Integer claimId);

    List<ItemHandover> findByOfficer_UserIdOrderByHandoverDateDesc(Integer officerUserId);

    boolean existsByClaim_ClaimIdAndHandoverType(Integer claimId, HandoverType handoverType);

    boolean existsByReport_ReportIdAndHandoverType(Integer reportId, HandoverType handoverType);
}
