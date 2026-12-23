package com.campusfind.claim.controller;

import com.campusfind.claim.dto.ClaimEvidenceResponse;
import com.campusfind.claim.service.ClaimEvidenceService;
import com.campusfind.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/claims/{claimPublicId}/evidence")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class ClaimEvidenceController {
    private final ClaimEvidenceService evidenceService;

    public ClaimEvidenceController(ClaimEvidenceService evidenceService) {
        this.evidenceService = evidenceService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public ClaimEvidenceResponse upload(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestPart("file") MultipartFile file) {
        return evidenceService.uploadEvidence(claimPublicId, userDetails.getUser().getUserId(), file);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public List<ClaimEvidenceResponse> list(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return evidenceService.getEvidenceForClaim(claimPublicId, userDetails.getUser().getUserId());
    }

    @GetMapping("/{evidenceId}/download")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public ResponseEntity<Resource> download(
            @PathVariable UUID claimPublicId,
            @PathVariable Integer evidenceId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        ClaimEvidenceService.EvidenceDownload download = evidenceService.downloadEvidence(
                claimPublicId, evidenceId, userDetails.getUser().getUserId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(download.downloadFilename(), StandardCharsets.UTF_8).build().toString())
                .body(download.resource());
    }
}
