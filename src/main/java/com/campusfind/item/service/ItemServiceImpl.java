package com.campusfind.item.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.category.entity.Category;
import com.campusfind.category.repository.CategoryRepository;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.exception.UnauthorizedActionException;
import com.campusfind.common.validation.InputNormalizer;
import com.campusfind.item.dto.CreateItemRequest;
import com.campusfind.item.dto.ItemMapper;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.PublicItemResponse;
import com.campusfind.item.dto.ItemStatusUpdateRequest;
import com.campusfind.item.dto.UpdateItemRequest;
import com.campusfind.item.dto.ReportReviewRequest;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.item.repository.ItemReportSpecification;
import com.campusfind.location.repository.LocationRepository;
import com.campusfind.location.entity.Location;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.claim.repository.ClaimHistoryRepository;
import com.campusfind.claim.entity.ClaimHistory;
import com.campusfind.claim.repository.ClaimReportStatusCount;
import com.campusfind.history.service.ItemStatusHistoryService;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class ItemServiceImpl implements ItemService {
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("createdAt"),
            Sort.Order.desc("reportId")
    );

    private final ItemReportRepository itemReportRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ItemMapper itemMapper;
    private final AuditLogService auditLogService;
    private final LocationRepository locationRepository;
    private final ClaimRepository claimRepository;
    private final ClaimHistoryRepository claimHistoryRepository;
    private final ItemStatusHistoryService historyService;
    private final NotificationService notificationService;
    private final UserRoleRepository userRoleRepository;

    public ItemServiceImpl(ItemReportRepository itemReportRepository,
                           CategoryRepository categoryRepository,
                           UserRepository userRepository,
                           ItemMapper itemMapper,
                           AuditLogService auditLogService,
                           LocationRepository locationRepository,
                           ClaimRepository claimRepository,
                           ClaimHistoryRepository claimHistoryRepository,
                           ItemStatusHistoryService historyService,
                           NotificationService notificationService,
                           UserRoleRepository userRoleRepository) {
        this.itemReportRepository = itemReportRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.itemMapper = itemMapper;
        this.auditLogService = auditLogService;
        this.locationRepository = locationRepository;
        this.claimRepository = claimRepository;
        this.claimHistoryRepository = claimHistoryRepository;
        this.historyService = historyService;
        this.notificationService = notificationService;
        this.userRoleRepository = userRoleRepository;
    }

    @Override
    @Transactional
    public ItemResponse createItem(Integer actorUserId, CreateItemRequest request) {
        User reporter = findUser(actorUserId);
        Category category = findCategory(request.categoryId());
        validateLocationId(request.locationId());

        ItemReport report = new ItemReport();
        report.setUser(reporter);
        report.setCategory(category);
        report.setLocationId(request.locationId());
        report.setItemName(request.itemName().trim());
        report.setDescription(request.description().trim());
        report.setVerificationDetails(InputNormalizer.blankToNull(request.verificationDetails()));
        report.setReportType(request.reportType());
        report.setStatus(request.reportType() == ReportType.LOST ? ItemStatus.LOST : ItemStatus.FOUND);
        report.setReviewStatus(request.reportType() == ReportType.LOST
                ? ReportReviewStatus.APPROVED : ReportReviewStatus.PENDING_REVIEW);
        report.setCustodyStatus(request.reportType() == ReportType.FOUND ? CustodyStatus.WITH_FINDER : null);
        report.setIncidentDate(request.incidentDate());

        ItemReport saved = itemReportRepository.save(report);
        historyService.record(saved, reporter, null, saved.getStatus(), "Item report created");
        auditLogService.record(
                reporter,
                "CREATE_ITEM",
                null,
                saved.getReportId(),
                "Reported " + saved.getReportType() + " item: " + saved.getItemName()
        );
        notificationService.createNotification(reporter, saved, null,
                NotificationType.REPORT_SUBMITTED, "Report submitted",
                "Your " + saved.getReportType() + " report for '" + saved.getItemName() + "' was submitted.");
        notifyActiveOperators(reporter, null, saved, null, NotificationType.REPORT_SUBMITTED,
                "New item report", "A " + saved.getReportType() + " item report was submitted for '"
                        + saved.getItemName() + "'.");
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse getItemById(Integer reportId) {
        return toResponse(findItemWithDetails(reportId));
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse getItemById(Integer reportId, Integer requesterUserId, boolean operationalAccess) {
        ItemReport report = findItemWithDetails(reportId);
        verifyReadAccess(report, requesterUserId, operationalAccess);
        return toResponse(report);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse getItemByPublicId(UUID publicId) {
        ItemReport report = itemReportRepository.findByPublicIdWithDetails(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        return toResponse(report);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse getItemByPublicId(UUID publicId, Integer requesterUserId, boolean operationalAccess) {
        ItemReport report = itemReportRepository.findByPublicIdWithDetails(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        verifyReadAccess(report, requesterUserId, operationalAccess);
        return toResponse(report);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicItemResponse getPublicItemByPublicId(UUID publicId) {
        return getPublicItemByPublicId(publicId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicItemResponse getPublicItemByPublicId(UUID publicId, Integer viewerUserId) {
        ItemReport report = itemReportRepository.findByPublicIdWithDetails(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        if (report.getReviewStatus() != ReportReviewStatus.APPROVED
                || (report.getStatus() != ItemStatus.LOST && report.getStatus() != ItemStatus.FOUND
                && report.getStatus() != ItemStatus.IN_OFFICE)) {
            throw new ResourceNotFoundException("Active item report not found");
        }
        ItemResponse item = toResponse(report);
        return PublicItemResponse.from(item, viewerUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicItemResponse> searchPublicItems(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate) {
        return searchPublicItems(reportType, status, categoryId, locationId, fromDate, toDate,
                keyword, reportedFromDate, reportedToDate, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicItemResponse> searchPublicItems(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate,
            Integer viewerUserId) {
        return searchItems(reportType, status, categoryId, locationId, fromDate, toDate, keyword,
                reportedFromDate, reportedToDate).stream()
                .filter(item -> item.status() == ItemStatus.LOST || item.status() == ItemStatus.FOUND
                        || item.status() == ItemStatus.IN_OFFICE)
                .filter(item -> item.reviewStatus() == ReportReviewStatus.APPROVED)
                .map(item -> PublicItemResponse.from(item, viewerUserId))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PublicItemResponse> searchPublicItemsPage(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate,
            Pageable pageable) {
        return searchPublicItemsPage(reportType, status, categoryId, locationId, fromDate, toDate,
                keyword, reportedFromDate, reportedToDate, pageable, null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PublicItemResponse> searchPublicItemsPage(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate,
            Pageable pageable,
            Integer viewerUserId) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BadRequestException("fromDate must not be after toDate");
        }
        if (reportedFromDate != null && reportedToDate != null && reportedFromDate.isAfter(reportedToDate)) {
            throw new BadRequestException("reportedFromDate must not be after reportedToDate");
        }

        List<ItemStatus> publicStatuses = List.of(ItemStatus.LOST, ItemStatus.FOUND, ItemStatus.IN_OFFICE);
        org.springframework.data.jpa.domain.Specification<ItemReport> visible = (root, query, cb) ->
                status != null && !publicStatuses.contains(status)
                        ? cb.disjunction()
                        : cb.and(root.get("status").in(publicStatuses),
                                cb.equal(root.get("reviewStatus"), ReportReviewStatus.APPROVED));
        var filters = ItemReportSpecification.withFilters(
                reportType, status, categoryId, locationId, null, fromDate, toDate,
                reportedFromDate, reportedToDate, keyword);
        Page<ItemReport> page = itemReportRepository.findAll(filters.and(visible), pageable);
        List<PublicItemResponse> content = toResponses(page.getContent()).stream()
                .map(item -> PublicItemResponse.from(item, viewerUserId))
                .toList();
        return new PageImpl<>(content, page.getPageable(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> searchItems(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword) {
        return searchItems(reportType, status, categoryId, locationId, fromDate, toDate, keyword, null, null);
    }

    private List<ItemResponse> searchItems(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BadRequestException("fromDate must not be after toDate");
        }
        if (reportedFromDate != null && reportedToDate != null && reportedFromDate.isAfter(reportedToDate)) {
            throw new BadRequestException("reportedFromDate must not be after reportedToDate");
        }

        return toResponses(itemReportRepository.findAll(
                        ItemReportSpecification.withFilters(
                                reportType,
                                status,
                                categoryId,
                                locationId,
                                null,
                                fromDate,
                                toDate,
                                reportedFromDate,
                                reportedToDate,
                                keyword
                        ),
                        DEFAULT_SORT
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> getMyItems(Integer userId) {
        return toResponses(itemReportRepository.findByUserIdWithDetailsOrderByCreatedAtDesc(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> getFoundReportsPendingReview() {
        return toResponses(itemReportRepository.findByReportTypeAndReviewStatusOrderByCreatedAtAsc(
                ReportType.FOUND, ReportReviewStatus.PENDING_REVIEW));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> getFoundReportsAwaitingReceipt() {
        return toResponses(itemReportRepository.findByReportTypeAndReviewStatusAndCustodyStatusOrderByCreatedAtAsc(
                ReportType.FOUND, ReportReviewStatus.APPROVED, CustodyStatus.WITH_FINDER));
    }

    @Override
    @Transactional
    public ItemResponse reviewFoundReport(UUID reportPublicId, Integer officerUserId, ReportReviewRequest request) {
        ItemReport report = itemReportRepository.findByPublicIdForUpdate(reportPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        if (report.getReportType() != ReportType.FOUND
                || report.getReviewStatus() != ReportReviewStatus.PENDING_REVIEW) {
            throw new ConflictException("Only found reports awaiting review can be reviewed");
        }
        if (request.decision() == ReportReviewStatus.PENDING_REVIEW) {
            throw new BadRequestException("A found report review must approve or reject the report");
        }
        String reason = InputNormalizer.blankToNull(request.reason());
        if (request.decision() == ReportReviewStatus.REJECTED && reason == null) {
            throw new BadRequestException("A rejection reason is required");
        }
        User officer = findUser(officerUserId);
        report.setReviewStatus(request.decision());
        report.setReviewedBy(officer);
        report.setReviewedAt(LocalDateTime.now(ZoneOffset.UTC));
        report.setReviewNote(reason);
        ItemReport saved = itemReportRepository.save(report);
        if (request.decision() == ReportReviewStatus.REJECTED) {
            rejectPendingClaims(saved, officer, "The found-item report was rejected: " + reason);
        }
        String action = request.decision() == ReportReviewStatus.APPROVED
                ? "REVIEW_FOUND_REPORT_APPROVED" : "REVIEW_FOUND_REPORT_REJECTED";
        auditLogService.recordTargetByIds(officerUserId, action, "ITEM_REPORT",
                report.getPublicId().toString(), reason == null ? "Found report approved" : reason);
        NotificationType type = request.decision() == ReportReviewStatus.APPROVED
                ? NotificationType.REPORT_APPROVED : NotificationType.REPORT_REJECTED;
        String decision = request.decision() == ReportReviewStatus.APPROVED ? "approved" : "rejected";
        notificationService.createNotification(report.getUser(), report, null, type,
                "Found report " + decision,
                "Your found-item report for '" + report.getItemName() + "' was " + decision
                        + (reason == null ? "." : ": " + reason));
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ItemResponse updateItem(Integer actorUserId, boolean isPrivileged, Integer reportId, UpdateItemRequest request) {
        ItemReport report = itemReportRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        verifyOwnershipOrPrivileged(report, actorUserId, isPrivileged);

        if (report.getStatus() == ItemStatus.CLOSED) {
            throw new BadRequestException("Closed item reports cannot be edited");
        }
        if (!isPrivileged && (report.getStatus() == ItemStatus.CLAIMED || report.getStatus() == ItemStatus.RETURNED)) {
            throw new BadRequestException("Item report cannot be edited once claimed or returned");
        }

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (!category.isActive() && !category.getCategoryId().equals(report.getCategory().getCategoryId())) {
            throw new BadRequestException("Select an active category for changed reports");
        }
        validateLocationId(request.locationId());

        report.setCategory(category);
        report.setLocationId(request.locationId());
        report.setItemName(request.itemName().trim());
        report.setDescription(request.description().trim());
        if (request.verificationDetails() != null) {
            report.setVerificationDetails(InputNormalizer.blankToNull(request.verificationDetails()));
        }
        report.setIncidentDate(request.incidentDate());

        ItemReport saved = itemReportRepository.save(report);
        User actor = findUser(actorUserId);
        auditLogService.record(
                actor,
                "UPDATE_ITEM",
                report.getUser(),
                saved.getReportId(),
                "Updated item report " + saved.getReportId()
        );
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ItemResponse updateItemStatus(
            Integer actorUserId,
            boolean isPrivileged,
            Integer reportId,
            ItemStatusUpdateRequest request) {
        ItemReport report = itemReportRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        verifyOwnershipOrPrivileged(report, actorUserId, isPrivileged);

        ItemStatus previousStatus = report.getStatus();
        ItemStatus targetStatus = request.status();
        validateStatusTransition(report, targetStatus, isPrivileged);

        report.setStatus(targetStatus);
        ItemReport saved = itemReportRepository.save(report);
        User actor = findUser(actorUserId);
        historyService.record(saved, actor, previousStatus, targetStatus, request.reason());
        if (targetStatus == ItemStatus.CLOSED) {
            rejectPendingClaims(saved, actor, "The item report was closed before your claim was reviewed.");
        }

        String reason = InputNormalizer.blankToNull(request.reason());
        String details = "Changed item status from " + previousStatus + " to " + targetStatus
                + (reason != null ? ": " + reason : "");

        auditLogService.record(actor, "UPDATE_ITEM_STATUS", report.getUser(), saved.getReportId(), details);
        User owner = report.getUser();
        String statusMessage = "The status of your item '" + saved.getItemName() + "' changed from "
                + previousStatus + " to " + targetStatus + (reason == null ? "." : ": " + reason);
        if (!owner.getUserId().equals(actorUserId)) {
            notificationService.createNotification(owner, saved, null,
                    NotificationType.ITEM_STATUS_UPDATE, "Item status changed", statusMessage);
        }
        notifyActiveOperators(actor, owner, saved, null, NotificationType.ITEM_STATUS_UPDATE,
                "Item report status updated", "The status of '" + saved.getItemName() + "' changed from "
                        + previousStatus + " to " + targetStatus + ".");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteItem(Integer actorUserId, boolean isPrivileged, Integer reportId) {
        ItemReport report = itemReportRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        verifyOwnershipOrPrivileged(report, actorUserId, isPrivileged);

        if (report.getStatus() == ItemStatus.CLAIMED || report.getStatus() == ItemStatus.RETURNED
                || report.getStatus() == ItemStatus.CLOSED) {
            throw new ConflictException("Claimed, returned, or already closed item reports cannot be archived");
        }
        User actor = findUser(actorUserId);
        ItemStatus previousStatus = report.getStatus();
        report.setStatus(ItemStatus.CLOSED);
        ItemReport archived = itemReportRepository.save(report);
        rejectPendingClaims(archived, actor,
                "The item report was archived before your claim was reviewed.");
        historyService.record(archived, actor, previousStatus, ItemStatus.CLOSED,
                "Report archived by its owner or an authorized operator");
        auditLogService.record(actor, "ARCHIVE_ITEM", report.getUser(), reportId,
                "Archived item report " + reportId);
        notificationService.createNotification(report.getUser(), archived, null,
                NotificationType.ITEM_STATUS_UPDATE, "Item report archived",
                "Your item report '" + report.getItemName() + "' was closed and retained in your report history.");
    }

    private ItemReport findItemWithDetails(Integer reportId) {
        return itemReportRepository.findByIdWithDetails(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
    }

    private ItemResponse toResponse(ItemReport report) {
        Location location = report.getLocationId() == null ? null
                : locationRepository.findById(report.getLocationId()).orElse(null);
        long pendingClaims = claimRepository.countByReport_ReportIdAndStatus(report.getReportId(), ClaimStatus.PENDING);
        boolean approved = claimRepository.existsByReport_ReportIdAndStatus(report.getReportId(), ClaimStatus.APPROVED);
        return itemMapper.toResponse(report, location, null, (int) pendingClaims, approved);
    }

    private List<ItemResponse> toResponses(List<ItemReport> reports) {
        if (reports.isEmpty()) return List.of();

        Set<Integer> reportIds = new HashSet<>();
        Set<Integer> locationIds = new HashSet<>();
        for (ItemReport report : reports) {
            reportIds.add(report.getReportId());
            if (report.getLocationId() != null) locationIds.add(report.getLocationId());
        }

        Map<Integer, Location> locations = new HashMap<>();
        if (!locationIds.isEmpty()) {
            locationRepository.findAllById(locationIds)
                    .forEach(location -> locations.put(location.getLocationId(), location));
        }

        Map<Integer, Map<ClaimStatus, Long>> claimCounts = new HashMap<>();
        for (ClaimReportStatusCount summary : claimRepository.summarizeByReportIds(reportIds)) {
            claimCounts.computeIfAbsent(summary.getReportId(), ignored -> new HashMap<>())
                    .put(summary.getStatus(), summary.getTotal());
        }

        return reports.stream().map(report -> {
            Map<ClaimStatus, Long> counts = claimCounts.getOrDefault(report.getReportId(), Map.of());
            int pendingCount = Math.toIntExact(counts.getOrDefault(ClaimStatus.PENDING, 0L));
            boolean approved = counts.getOrDefault(ClaimStatus.APPROVED, 0L) > 0;
            return itemMapper.toResponse(report, locations.get(report.getLocationId()),
                    null, pendingCount, approved);
        }).toList();
    }

    private void rejectPendingClaims(ItemReport report, User reviewer, String reviewNote) {
        List<ClaimStatus> openStatuses = List.of(ClaimStatus.PENDING, ClaimStatus.ASSIGNED,
                ClaimStatus.UNDER_REVIEW, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED);
        List<Claim> pendingClaims = claimRepository.findByReport_ReportIdAndStatusInOrderByCreatedAtAsc(
                report.getReportId(), openStatuses);
        if (pendingClaims.isEmpty()) return;

        LocalDateTime decisionTime = LocalDateTime.now(ZoneOffset.UTC);
        for (Claim pending : pendingClaims) {
            ClaimStatus previous = pending.getStatus();
            pending.setStatus(ClaimStatus.REJECTED);
            pending.setReviewedBy(reviewer);
            pending.setReviewNote(reviewNote);
            pending.setReviewedAt(decisionTime);
            ClaimHistory event = new ClaimHistory();
            event.setClaim(pending);
            event.setActor(reviewer);
            event.setAssignedOfficer(pending.getAssignedOfficer());
            event.setAction("CLAIM_AUTO_REJECTED");
            event.setFromStatus(previous);
            event.setToStatus(ClaimStatus.REJECTED);
            event.setDetails(reviewNote);
            claimHistoryRepository.save(event);
            auditLogService.record(reviewer, "AUTO_REJECT_CLAIM", pending.getClaimant(),
                    report.getReportId(), "Claim " + pending.getPublicId() + " closed with the item report");
            notificationService.createNotification(pending.getClaimant(), report, pending,
                    NotificationType.CLAIM_UPDATE, "Claim closed",
                    "Your pending claim for '" + report.getItemName() + "' was closed with the item report.");
        }
        claimRepository.saveAll(pendingClaims);
    }

    private void notifyActiveOperators(User excludedUser, User alsoExcludedUser, ItemReport report,
                                       Claim claim, NotificationType type,
                                       String title, String message) {
        Integer excludedId = excludedUser == null ? null : excludedUser.getUserId();
        Integer alsoExcludedId = alsoExcludedUser == null ? null : alsoExcludedUser.getUserId();
        for (User operator : userRoleRepository.findActiveOperators()) {
            Integer operatorId = operator.getUserId();
            if (Objects.equals(operatorId, excludedId) || Objects.equals(operatorId, alsoExcludedId)) continue;
            notificationService.createNotification(operator, report, claim, type, title, message);
        }
    }

    private Category findCategory(Integer categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(Category::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active category not found"));
    }

    private User findUser(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateLocationId(Integer locationId) {
        if (locationId != null && locationId <= 0) {
            throw new BadRequestException("locationId must be a positive integer");
        }
        if (locationId != null && locationRepository.findById(locationId).filter(Location::isActive).isEmpty()) {
            throw new ResourceNotFoundException("Active campus location not found");
        }
    }

    private void verifyOwnershipOrPrivileged(ItemReport report, Integer actorUserId, boolean isPrivileged) {
        if (!isPrivileged && !report.getUser().getUserId().equals(actorUserId)) {
            throw new UnauthorizedActionException("You are not authorized to modify this item report");
        }
    }

    private void verifyReadAccess(ItemReport report, Integer requesterUserId, boolean operationalAccess) {
        if (!operationalAccess && !report.getUser().getUserId().equals(requesterUserId)) {
            throw new UnauthorizedActionException("You are not authorized to view this item report");
        }
    }

    private void validateStatusTransition(ItemReport report, ItemStatus targetStatus, boolean isPrivileged) {
        ItemStatus currentStatus = report.getStatus();
        if (currentStatus == targetStatus) {
            throw new BadRequestException("Item report already has status " + targetStatus);
        }
        if (currentStatus == ItemStatus.CLOSED) {
            throw new BadRequestException("Closed item reports cannot change status");
        }
        if (targetStatus == ItemStatus.CLOSED
                && (currentStatus == ItemStatus.LOST || currentStatus == ItemStatus.FOUND
                || currentStatus == ItemStatus.IN_OFFICE)) {
            return;
        }
        throw new BadRequestException("Item status changes must use report review, claim review, or physical handover workflows");
    }
}
