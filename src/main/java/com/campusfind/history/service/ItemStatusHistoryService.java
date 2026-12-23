package com.campusfind.history.service;

import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.user.entity.User;

public interface ItemStatusHistoryService {
    void record(ItemReport report, User changedBy, ItemStatus oldStatus, ItemStatus newStatus, String reason);
}
