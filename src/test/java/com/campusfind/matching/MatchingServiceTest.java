package com.campusfind.matching;

import com.campusfind.category.entity.Category;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.item.service.ItemService;
import com.campusfind.location.repository.LocationRepository;
import com.campusfind.matching.service.MatchingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {
    @Mock
    private ItemReportRepository reportRepository;
    @Mock
    private ItemService itemService;
    @Mock
    private LocationRepository locationRepository;
    @InjectMocks
    private MatchingService matchingService;

    @Test
    void findsScoredOppositeTypeCandidateForSameCategory() {
        LocalDate incidentDate = LocalDate.of(2026, 12, 1);
        Category category = new Category();
        category.setCategoryId(4);
        category.setCategoryName("Electronics");

        ItemReport source = report(101, UUID.randomUUID(), category, ReportType.LOST, ItemStatus.LOST,
                "Black Samsung phone", "Black Samsung phone with cracked screen", 12, incidentDate);
        ItemReport candidate = report(202, UUID.randomUUID(), category, ReportType.FOUND, ItemStatus.FOUND,
                "Samsung black phone", "Found a Samsung phone with cracked screen", 12, incidentDate);

        when(reportRepository.findByPublicIdWithDetails(source.getPublicId())).thenReturn(Optional.of(source));
        when(reportRepository.findMatchCandidates(
                eq(ReportType.FOUND), eq(4), eq(List.of(ItemStatus.FOUND)), eq(101)))
                .thenReturn(List.of(candidate));
        when(itemService.getItemByPublicId(candidate.getPublicId())).thenReturn(new ItemResponse(
                candidate.getReportId(), candidate.getItemName(), candidate.getDescription(), candidate.getReportType(),
                candidate.getStatus(), candidate.getIncidentDate(), 4, "Electronics", 12,
                1, "Reporter", LocalDateTime.now(), null, candidate.getPublicId()
        ));

        var results = matchingService.findCandidates(source.getPublicId());

        assertEquals(1, results.size());
        assertEquals(candidate.getPublicId(), results.getFirst().publicId());
        assertEquals(100, results.getFirst().matchScore());
        verify(reportRepository).findMatchCandidates(
                ReportType.FOUND, 4, List.of(ItemStatus.FOUND), 101);
    }

    private ItemReport report(
            int id,
            UUID publicId,
            Category category,
            ReportType reportType,
            ItemStatus status,
            String name,
            String description,
            int locationId,
            LocalDate incidentDate) {
        ItemReport report = new ItemReport();
        report.setReportId(id);
        report.setPublicId(publicId);
        report.setCategory(category);
        report.setReportType(reportType);
        report.setStatus(status);
        report.setItemName(name);
        report.setDescription(description);
        report.setLocationId(locationId);
        report.setIncidentDate(incidentDate);
        report.setCreatedAt(incidentDate.atStartOfDay());
        return report;
    }
}
