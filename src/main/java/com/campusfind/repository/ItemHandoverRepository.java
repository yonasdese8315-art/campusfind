package com.campusfind.repository;

import com.campusfind.entity.ItemHandover;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemHandoverRepository extends JpaRepository<ItemHandover, Integer> {
    List<ItemHandover> findByReportReportIdOrderByHandoverDateDesc(Integer reportId);
}