package com.campusfind.claim.service;

import com.campusfind.claim.dto.ClaimEvidenceResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Backend 3 contract for private claim-evidence files.
 * Implementations must authorize every operation and use Backend 2's agreed private storage utility.
 */
public interface ClaimEvidenceService {

    ClaimEvidenceResponse uploadEvidence(UUID claimPublicId, Integer requesterUserId, MultipartFile file);

    List<ClaimEvidenceResponse> getEvidenceForClaim(UUID claimPublicId, Integer requesterUserId);

    EvidenceDownload downloadEvidence(UUID claimPublicId, Integer evidenceId, Integer requesterUserId);

    /** Download payload deliberately contains no filesystem path. */
    record EvidenceDownload(Resource resource, String contentType, String downloadFilename) {
    }
}
