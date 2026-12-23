package com.campusfind.history.service;

import com.campusfind.history.entity.ItemStatusHistory;
import com.campusfind.history.repository.ItemStatusHistoryRepository;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemStatusHistoryServiceImpl implements ItemStatusHistoryService {
    private static final int MAX_REASON_LENGTH = 500;
    private final ItemStatusHistoryRepository repository;

    public ItemStatusHistoryServiceImpl(ItemStatusHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void record(ItemReport report, User changedBy, ItemStatus oldStatus, ItemStatus newStatus, String reason) {
        if (report == null || changedBy == null || newStatus == null) {
            return;
        }
        ItemStatusHistory entry = new ItemStatusHistory();
        entry.setReport(report);
        entry.setChangedBy(changedBy);
        entry.setOldStatus(oldStatus != null ? oldStatus.name() : null);
        entry.setNewStatus(newStatus.name());
        if (reason != null && !reason.isBlank()) {
            String trimmed = reason.trim();
            entry.setChangeReason(trimmed.length() <= MAX_REASON_LENGTH ? trimmed : trimmed.substring(0, MAX_REASON_LENGTH));
        }
        repository.save(entry);
    }
}
