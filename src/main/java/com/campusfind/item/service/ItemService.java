package com.campusfind.item.service;

import com.campusfind.item.dto.CreateItemRequest;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.PublicItemResponse;
import com.campusfind.item.dto.ItemStatusUpdateRequest;
import com.campusfind.item.dto.UpdateItemRequest;
import com.campusfind.item.dto.ReportReviewRequest;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ItemService {
    ItemResponse createItem(Integer actorUserId, CreateItemRequest request);

    ItemResponse getItemById(Integer reportId);

    ItemResponse getItemById(Integer reportId, Integer requesterUserId, boolean operationalAccess);

    ItemResponse getItemByPublicId(UUID publicId);

    ItemResponse getItemByPublicId(UUID publicId, Integer requesterUserId, boolean operationalAccess);

    PublicItemResponse getPublicItemByPublicId(UUID publicId);

    PublicItemResponse getPublicItemByPublicId(UUID publicId, Integer viewerUserId);

    List<PublicItemResponse> searchPublicItems(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate
    );

    List<PublicItemResponse> searchPublicItems(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate,
            Integer viewerUserId
    );

    Page<PublicItemResponse> searchPublicItemsPage(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword,
            LocalDate reportedFromDate,
            LocalDate reportedToDate,
            Pageable pageable
    );

    Page<PublicItemResponse> searchPublicItemsPage(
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
            Integer viewerUserId
    );

    List<ItemResponse> searchItems(
            ReportType reportType,
            ItemStatus status,
            Integer categoryId,
            Integer locationId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword
    );

    List<ItemResponse> getMyItems(Integer userId);

    ItemResponse updateItem(Integer actorUserId, boolean isPrivileged, Integer reportId, UpdateItemRequest request);

    ItemResponse updateItemStatus(
            Integer actorUserId,
            boolean isPrivileged,
            Integer reportId,
            ItemStatusUpdateRequest request
    );

    void deleteItem(Integer actorUserId, boolean isPrivileged, Integer reportId);

    List<ItemResponse> getFoundReportsPendingReview();

    List<ItemResponse> getFoundReportsAwaitingReceipt();

    ItemResponse reviewFoundReport(UUID reportPublicId, Integer officerUserId, ReportReviewRequest request);
}
