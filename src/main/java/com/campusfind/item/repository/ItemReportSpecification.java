package com.campusfind.item.repository;

import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class ItemReportSpecification {
    private ItemReportSpecification() {
    }

    public static Specification<ItemReport> withFilters(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            Collection<Integer> locationIds,
            LocalDate fromDate,
            LocalDate toDate,
            LocalDate reportedFromDate,
            LocalDate reportedToDate,
            String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (reportType != null) {
                predicates.add(cb.equal(root.get("reportType"), reportType));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("categoryId"), categoryId));
            }
            if (locationId != null) {
                predicates.add(cb.equal(root.get("locationId"), locationId));
            }
            if (locationIds != null) {
                if (locationIds.isEmpty()) {
                    predicates.add(cb.disjunction());
                } else {
                    predicates.add(root.get("locationId").in(locationIds));
                }
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("incidentDate"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("incidentDate"), toDate));
            }
            if (reportedFromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), reportedFromDate.atStartOfDay()));
            }
            if (reportedToDate != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), reportedToDate.plusDays(1).atStartOfDay()));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("itemName")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("locationDetail"), "")), pattern)
                ));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
