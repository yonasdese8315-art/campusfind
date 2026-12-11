package com.campusfind.item.dto;

import com.campusfind.item.entity.ItemReport;
import org.springframework.stereotype.Component;

@Component
public class ItemMapper {
    public ItemResponse toResponse(ItemReport report) {
        return new ItemResponse(
                report.getReportId(),
                report.getItemName(),
                report.getDescription(),
                report.getReportType(),
                report.getStatus(),
                report.getIncidentDate(),
                report.getCategory().getCategoryId(),
                report.getCategory().getCategoryName(),
                report.getLocationId(),
                report.getUser().getUserId(),
                report.getUser().getFullName(),
                report.getCreatedAt(),
                report.getUpdatedAt()
        );
    }
}
