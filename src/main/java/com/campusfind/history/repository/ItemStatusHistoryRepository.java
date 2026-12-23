package com.campusfind.history.repository;

import com.campusfind.history.entity.ItemStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemStatusHistoryRepository extends JpaRepository<ItemStatusHistory, Integer> {
    List<ItemStatusHistory> findByReport_ReportIdOrderByChangedAtDesc(Integer reportId);

    List<ItemStatusHistory> findByReport_User_UserIdOrderByChangedAtDesc(Integer userId);

    List<ItemStatusHistory> findTop50ByReport_User_UserIdOrderByChangedAtDesc(Integer userId);

    void deleteByReport_ReportId(Integer reportId);
}
