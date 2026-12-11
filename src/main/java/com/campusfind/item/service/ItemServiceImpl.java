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
import com.campusfind.item.dto.ItemStatusUpdateRequest;
import com.campusfind.item.dto.UpdateItemRequest;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.item.repository.ItemReportSpecification;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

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

    public ItemServiceImpl(ItemReportRepository itemReportRepository,
                           CategoryRepository categoryRepository,
                           UserRepository userRepository,
                           ItemMapper itemMapper,
                           AuditLogService auditLogService) {
        this.itemReportRepository = itemReportRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.itemMapper = itemMapper;
        this.auditLogService = auditLogService;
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
        report.setReportType(request.reportType());
        report.setStatus(request.reportType() == ReportType.LOST ? ItemStatus.LOST : ItemStatus.FOUND);
        report.setIncidentDate(request.incidentDate());

        ItemReport saved = itemReportRepository.save(report);
        auditLogService.record(
                reporter,
                "CREATE_ITEM",
                null,
                saved.getReportId(),
                "Reported " + saved.getReportType() + " item: " + saved.getItemName()
        );
        return itemMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse getItemById(Integer reportId) {
        return itemMapper.toResponse(findItemWithDetails(reportId));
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
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BadRequestException("fromDate must not be after toDate");
        }

        return itemReportRepository.findAll(
                        ItemReportSpecification.withFilters(
                                reportType,
                                status,
                                categoryId,
                                locationId,
                                fromDate,
                                toDate,
                                keyword
                        ),
                        DEFAULT_SORT
                ).stream()
                .map(itemMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> getMyItems(Integer userId) {
        return itemReportRepository.findByUserIdWithDetailsOrderByCreatedAtDesc(userId).stream()
                .map(itemMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ItemResponse updateItem(Integer actorUserId, boolean isPrivileged, Integer reportId, UpdateItemRequest request) {
        ItemReport report = findItemWithDetails(reportId);
        verifyOwnershipOrPrivileged(report, actorUserId, isPrivileged);

        if (report.getStatus() == ItemStatus.CLOSED) {
            throw new BadRequestException("Closed item reports cannot be edited");
        }
        if (!isPrivileged && (report.getStatus() == ItemStatus.CLAIMED || report.getStatus() == ItemStatus.RETURNED)) {
            throw new BadRequestException("Item report cannot be edited once claimed or returned");
        }

        Category category = findCategory(request.categoryId());
        validateLocationId(request.locationId());

        report.setCategory(category);
        report.setLocationId(request.locationId());
        report.setItemName(request.itemName().trim());
        report.setDescription(request.description().trim());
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
        return itemMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ItemResponse updateItemStatus(
            Integer actorUserId,
            boolean isPrivileged,
            Integer reportId,
            ItemStatusUpdateRequest request) {
        ItemReport report = findItemWithDetails(reportId);
        verifyOwnershipOrPrivileged(report, actorUserId, isPrivileged);

        ItemStatus previousStatus = report.getStatus();
        ItemStatus targetStatus = request.status();
        validateStatusTransition(report, targetStatus, isPrivileged);

        report.setStatus(targetStatus);
        ItemReport saved = itemReportRepository.save(report);

        String reason = InputNormalizer.blankToNull(request.reason());
        String details = "Changed item status from " + previousStatus + " to " + targetStatus
                + (reason != null ? ": " + reason : "");

        User actor = findUser(actorUserId);
        auditLogService.record(actor, "UPDATE_ITEM_STATUS", report.getUser(), saved.getReportId(), details);
        return itemMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteItem(Integer actorUserId, boolean isPrivileged, Integer reportId) {
        ItemReport report = findItemWithDetails(reportId);
        verifyOwnershipOrPrivileged(report, actorUserId, isPrivileged);

        if (report.getStatus() == ItemStatus.CLAIMED || report.getStatus() == ItemStatus.RETURNED) {
            throw new ConflictException("Claimed or returned item reports cannot be deleted");
        }

        User actor = findUser(actorUserId);
        String itemName = report.getItemName();
        itemReportRepository.delete(report);

        auditLogService.record(
                actor,
                "DELETE_ITEM",
                report.getUser(),
                null,
                "Deleted item report " + reportId + " (" + itemName + ")"
        );
    }

    private ItemReport findItemWithDetails(Integer reportId) {
        return itemReportRepository.findByIdWithDetails(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
    }

    private Category findCategory(Integer categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private User findUser(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateLocationId(Integer locationId) {
        if (locationId != null && locationId <= 0) {
            throw new BadRequestException("locationId must be a positive integer");
        }
    }

    private void verifyOwnershipOrPrivileged(ItemReport report, Integer actorUserId, boolean isPrivileged) {
        if (!isPrivileged && !report.getUser().getUserId().equals(actorUserId)) {
            throw new UnauthorizedActionException("You are not authorized to modify this item report");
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
        if (report.getReportType() == ReportType.LOST && targetStatus == ItemStatus.FOUND) {
            throw new BadRequestException("A LOST item report cannot transition to FOUND");
        }
        if (report.getReportType() == ReportType.FOUND && targetStatus == ItemStatus.LOST) {
            throw new BadRequestException("A FOUND item report cannot transition to LOST");
        }
        if (currentStatus == ItemStatus.RETURNED && targetStatus != ItemStatus.CLOSED) {
            throw new BadRequestException("Returned item reports can only transition to CLOSED");
        }
        if (!isPrivileged) {
            if (targetStatus == ItemStatus.CLAIMED || currentStatus == ItemStatus.CLAIMED) {
                throw new UnauthorizedActionException("Only officers or administrators can manage CLAIMED status");
            }
            if (report.getReportType() == ReportType.FOUND && targetStatus == ItemStatus.RETURNED) {
                throw new UnauthorizedActionException("Only officers or administrators can mark FOUND items as RETURNED");
            }
        }
    }
}
