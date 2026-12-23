package com.campusfind.image.repository;

import com.campusfind.image.entity.ItemImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ItemImageRepository extends JpaRepository<ItemImage, Integer> {
    List<ItemImage> findByReport_ReportIdOrderByUploadedAtAsc(Integer reportId);

    Optional<ItemImage> findByImagePath(String imagePath);

    Optional<ItemImage> findByImageIdAndReport_ReportId(Integer imageId, Integer reportId);

    List<ItemImage> findByReport_ReportIdInOrderByUploadedAtAsc(Collection<Integer> reportIds);

    void deleteByReport_ReportId(Integer reportId);
}
