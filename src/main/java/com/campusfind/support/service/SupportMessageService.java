package com.campusfind.support.service;

import com.campusfind.support.dto.CreateSupportMessageRequest;
import com.campusfind.support.dto.SupportMessageResponse;
import com.campusfind.support.dto.UpdateSupportMessageStatusRequest;

import java.util.List;
import java.util.UUID;

public interface SupportMessageService {
    void submit(CreateSupportMessageRequest request, String remoteAddress);
    List<SupportMessageResponse> getInbox();
    SupportMessageResponse updateStatus(UUID publicId, UpdateSupportMessageStatusRequest request, Integer actorUserId);
}
