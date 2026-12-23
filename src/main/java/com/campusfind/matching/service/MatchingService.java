package com.campusfind.matching.service;

import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.item.service.ItemService;
import com.campusfind.location.entity.Location;
import com.campusfind.location.repository.LocationRepository;
import com.campusfind.matching.dto.MatchCandidateResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class MatchingService {
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "from", "this", "that", "item", "lost", "found"
    );
    private static final int MINIMUM_SCORE = 40;
    private static final int MAX_RESULTS = 8;

    private final ItemReportRepository reportRepository;
    private final ItemService itemService;
    private final LocationRepository locationRepository;

    public MatchingService(
            ItemReportRepository reportRepository,
            ItemService itemService,
            LocationRepository locationRepository) {
        this.reportRepository = reportRepository;
        this.itemService = itemService;
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<MatchCandidateResponse> findCandidates(UUID reportPublicId) {
        ItemReport source = reportRepository.findByPublicIdWithDetails(reportPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        if (source.getStatus() != ItemStatus.LOST && source.getStatus() != ItemStatus.FOUND) {
            return List.of();
        }

        ReportType oppositeType = source.getReportType() == ReportType.LOST ? ReportType.FOUND : ReportType.LOST;
        List<ItemReport> candidates = reportRepository.findMatchCandidates(
                oppositeType,
                source.getCategory().getCategoryId(),
                List.of(oppositeType == ReportType.LOST ? ItemStatus.LOST : ItemStatus.FOUND),
                source.getReportId()
        );
        return candidates.stream()
                .map(candidate -> new ScoredCandidate(candidate, score(source, candidate)))
                .filter(candidate -> candidate.score() >= MINIMUM_SCORE)
                .sorted(Comparator.comparingInt(ScoredCandidate::score).reversed()
                        .thenComparing(candidate -> candidate.report().getIncidentDate(), Comparator.reverseOrder()))
                .limit(MAX_RESULTS)
                .map(candidate -> toResponse(candidate.report(), candidate.score()))
                .toList();
    }

    private int score(ItemReport source, ItemReport candidate) {
        int score = 30; // Same category is required by the candidate query.
        score += (int) Math.round(tokenSimilarity(source.getItemName(), candidate.getItemName()) * 40);
        score += (int) Math.round(tokenSimilarity(
                source.getDescription() + " " + source.getItemName(),
                candidate.getDescription() + " " + candidate.getItemName()
        ) * 20);

        if (source.getLocationId() != null && source.getLocationId().equals(candidate.getLocationId())) {
            score += 15;
        }
        long daysApart = Math.abs(ChronoUnit.DAYS.between(source.getIncidentDate(), candidate.getIncidentDate()));
        if (daysApart <= 1) score += 15;
        else if (daysApart <= 7) score += 10;
        else if (daysApart <= 30) score += 5;

        return Math.min(score, 100);
    }

    private MatchCandidateResponse toResponse(ItemReport report, int score) {
        ItemResponse item = itemService.getItemByPublicId(report.getPublicId());
        String locationName = item.locationName();
        if (locationName == null && report.getLocationId() != null) {
            Location location = locationRepository.findById(report.getLocationId()).orElse(null);
            locationName = location == null ? null : location.getFormattedName();
        }
        return new MatchCandidateResponse(
                item.publicId(),
                item.itemName(),
                item.categoryName(),
                item.reportType(),
                item.status(),
                locationName,
                item.incidentDate(),
                score
        );
    }

    private double tokenSimilarity(String left, String right) {
        Set<String> leftTokens = tokens(left);
        Set<String> rightTokens = tokens(right);
        if (leftTokens.isEmpty() || rightTokens.isEmpty()) return 0;
        long intersection = leftTokens.stream().filter(rightTokens::contains).count();
        long union = leftTokens.size() + rightTokens.size() - intersection;
        return union == 0 ? 0 : (double) intersection / union;
    }

    private Set<String> tokens(String text) {
        if (text == null || text.isBlank()) return Set.of();
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(token -> token.length() > 2 && !STOP_WORDS.contains(token))
                .collect(Collectors.toSet());
    }

    private record ScoredCandidate(ItemReport report, int score) {
    }
}
