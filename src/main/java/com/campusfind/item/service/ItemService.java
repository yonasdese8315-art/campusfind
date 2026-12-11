package com.campusfind.item.service;

import com.campusfind.item.dto.CreateItemRequest;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.ItemStatusUpdateRequest;
import com.campusfind.item.dto.UpdateItemRequest;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;

import java.time.LocalDate;
import java.util.List;

public interface ItemService {
    ItemResponse createItem(Integer actorUserId, CreateItemRequest request);

    ItemResponse getItemById(Integer reportId);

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
}
