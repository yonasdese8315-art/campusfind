package com.campusfind.handover.service;

import com.campusfind.handover.dto.HandoverRequest;
import com.campusfind.handover.dto.HandoverResponse;

import java.util.List;
import java.util.UUID;

/**
 * Backend 3 contract for recording and querying item handovers.
 * Implementation must delegate report status changes to Backend 2's agreed service API.
 */
public interface HandoverService {

    HandoverResponse recordHandover(HandoverRequest request, Integer officerUserId);

    List<HandoverResponse> getHandoversForReport(UUID reportPublicId, Integer requesterUserId);

    List<HandoverResponse> getMyHandovers(Integer officerUserId);

    List<HandoverResponse> getAllHandovers();

    List<HandoverResponse> getRecentHandoversForOfficer(Integer officerUserId);

    List<HandoverResponse> getRecentHandovers();
}
