package com.campusfind.item.repository;

import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.CustodyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemReportRepository extends JpaRepository<ItemReport, Integer>, JpaSpecificationExecutor<ItemReport> {
    boolean existsByCategoryCategoryId(Integer categoryId);

    boolean existsByLocationId(Integer locationId);

    long countByReportType(com.campusfind.item.entity.ReportType reportType);

    long countByStatus(com.campusfind.item.entity.ItemStatus status);

    long countByReportTypeAndReviewStatus(com.campusfind.item.entity.ReportType reportType,
                                          com.campusfind.item.entity.ReportReviewStatus reviewStatus);

    long countByReportTypeAndReviewStatusAndCustodyStatus(
            com.campusfind.item.entity.ReportType reportType,
            com.campusfind.item.entity.ReportReviewStatus reviewStatus,
            com.campusfind.item.entity.CustodyStatus custodyStatus);

    long countByReportTypeAndCustodyStatus(com.campusfind.item.entity.ReportType reportType,
                                          com.campusfind.item.entity.CustodyStatus custodyStatus);

    long countByUser_UserIdAndReportType(Integer userId, com.campusfind.item.entity.ReportType reportType);

    List<ItemReport> findByReportTypeAndReviewStatusOrderByCreatedAtAsc(
            ReportType reportType, ReportReviewStatus reviewStatus);

    List<ItemReport> findByReportTypeAndReviewStatusAndCustodyStatusOrderByCreatedAtAsc(
            ReportType reportType, ReportReviewStatus reviewStatus, CustodyStatus custodyStatus);

    Optional<ItemReport> findByPublicId(UUID publicId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ItemReport r where r.publicId = :publicId")
    Optional<ItemReport> findByPublicIdForUpdate(@Param("publicId") UUID publicId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ItemReport r where r.reportId = :reportId")
    Optional<ItemReport> findByIdForUpdate(@Param("reportId") Integer reportId);

    @EntityGraph(attributePaths = {"user", "category"})
    @Query("""
            SELECT r FROM ItemReport r
            WHERE r.reportType = :reportType
              AND r.category.categoryId = :categoryId
              AND r.status IN :statuses
              AND r.reportId <> :excludedReportId
            ORDER BY r.createdAt DESC, r.reportId DESC
            """)
    List<ItemReport> findMatchCandidates(
            @Param("reportType") ReportType reportType,
            @Param("categoryId") Integer categoryId,
            @Param("statuses") List<ItemStatus> statuses,
            @Param("excludedReportId") Integer excludedReportId);

    @Query("""
            SELECT r FROM ItemReport r
            JOIN FETCH r.user
            JOIN FETCH r.category
            WHERE r.reportId = :reportId
            """)
    Optional<ItemReport> findByIdWithDetails(@Param("reportId") Integer reportId);

    @Query("""
            SELECT r FROM ItemReport r
            JOIN FETCH r.user
            JOIN FETCH r.category
            WHERE r.publicId = :publicId
            """)
    Optional<ItemReport> findByPublicIdWithDetails(@Param("publicId") UUID publicId);

    @Query("""
            SELECT r FROM ItemReport r
            JOIN FETCH r.user
            JOIN FETCH r.category
            WHERE r.user.userId = :userId
            ORDER BY r.createdAt DESC, r.reportId DESC
            """)
    List<ItemReport> findByUserIdWithDetailsOrderByCreatedAtDesc(@Param("userId") Integer userId);

    @Override
    @EntityGraph(attributePaths = {"user", "category"})
    List<ItemReport> findAll(Specification<ItemReport> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"user", "category"})
    Page<ItemReport> findAll(Specification<ItemReport> spec, Pageable pageable);
}
