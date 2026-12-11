package com.campusfind.item.repository;

import com.campusfind.item.entity.ItemReport;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ItemReportRepository extends JpaRepository<ItemReport, Integer>, JpaSpecificationExecutor<ItemReport> {
    boolean existsByCategoryCategoryId(Integer categoryId);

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
            WHERE r.user.userId = :userId
            ORDER BY r.createdAt DESC, r.reportId DESC
            """)
    List<ItemReport> findByUserIdWithDetailsOrderByCreatedAtDesc(@Param("userId") Integer userId);

    @Override
    @EntityGraph(attributePaths = {"user", "category"})
    List<ItemReport> findAll(Specification<ItemReport> spec, Sort sort);
}
