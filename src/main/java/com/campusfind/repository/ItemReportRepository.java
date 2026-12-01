package com.campusfind.repository;

import com.campusfind.entity.ItemReport;
import com.campusfind.enums.ReportType;
import com.campusfind.enums.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItemReportRepository extends JpaRepository<ItemReport, Integer> {
    Optional<ItemReport> findByReferenceCode(String referenceCode);
    List<ItemReport> findByReportTypeAndReviewStatus(ReportType reportType, ReviewStatus reviewStatus);
    List<ItemReport> findByCreatedByUserId(Integer userId);
}