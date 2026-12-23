package com.campusfind.claim.service;

import com.campusfind.common.file.FileSignatureValidator;
import com.campusfind.claim.dto.ClaimEvidenceResponse;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimEvidence;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimEvidenceRepository;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ClaimEvidenceServiceImpl implements ClaimEvidenceService {
    private static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;
    private final ClaimRepository claimRepository;
    private final ClaimEvidenceRepository evidenceRepository;
    private final UserRepository userRepository;
    private final Path storageDirectory;

    public ClaimEvidenceServiceImpl(
            ClaimRepository claimRepository,
            ClaimEvidenceRepository evidenceRepository,
            UserRepository userRepository,
            @Value("${campusfind.storage.claim-evidence:uploads/claim-evidence}") String storageDirectory) {
        this.claimRepository = claimRepository;
        this.evidenceRepository = evidenceRepository;
        this.userRepository = userRepository;
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    @Override
    @Transactional
    public ClaimEvidenceResponse uploadEvidence(UUID claimPublicId, Integer requesterUserId, MultipartFile file) {
        Claim claim = findClaim(claimPublicId);
        if (!claim.getClaimant().getUserId().equals(requesterUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the claimant can upload evidence");
        }
        if (claim.getStatus() != ClaimStatus.PENDING
                && claim.getStatus() != ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Evidence can only be uploaded before review or when additional information is requested");
        }
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Evidence file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Evidence file must not exceed 5 MB");
        }
        String contentType = normalizeContentType(file.getContentType());
        if (!FileSignatureValidator.matches(file, contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Evidence content does not match the declared file type");
        }
        String extension = extensionFor(contentType);
        String storedName = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(storageDirectory);
            Path destination = storageDirectory.resolve(storedName).normalize();
            if (!destination.startsWith(storageDirectory)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
            }
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            ClaimEvidence evidence = new ClaimEvidence();
            evidence.setClaim(claim);
            evidence.setFilePath(destination.toString());
            evidence.setFileType(contentType);
            return toResponse(evidenceRepository.save(evidence));
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store evidence file", ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimEvidenceResponse> getEvidenceForClaim(UUID claimPublicId, Integer requesterUserId) {
        Claim claim = findClaim(claimPublicId);
        requireEvidenceReadAccess(claim, requesterUserId);
        return evidenceRepository.findByClaim_ClaimIdOrderByUploadedAtDesc(claim.getClaimId())
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EvidenceDownload downloadEvidence(UUID claimPublicId, Integer evidenceId, Integer requesterUserId) {
        Claim claim = findClaim(claimPublicId);
        requireEvidenceReadAccess(claim, requesterUserId);
        ClaimEvidence evidence = evidenceRepository.findByEvidenceIdAndClaim_ClaimId(evidenceId, claim.getClaimId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence not found"));
        Path path = Path.of(evidence.getFilePath()).toAbsolutePath().normalize();
        if (!path.startsWith(storageDirectory) || !Files.isRegularFile(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence file not found");
        }
        String filename = "claim-evidence-" + evidence.getEvidenceId() + extensionFor(evidence.getFileType());
        return new EvidenceDownload(new FileSystemResource(path), evidence.getFileType(), filename);
    }

    private Claim findClaim(UUID publicId) {
        return claimRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found"));
    }

    private void requireEvidenceReadAccess(Claim claim, Integer requesterUserId) {
        if (claim.getClaimant().getUserId().equals(requesterUserId)) return;
        if (hasAdminRole()) return;
        if (hasOfficerRole() && claim.getAssignedOfficer() != null
                && claim.getAssignedOfficer().getUserId().equals(requesterUserId)) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to access this claim evidence");
    }

    private boolean hasOfficerRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER"));
    }

    private boolean hasAdminRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).anyMatch(role -> role.equals("ROLE_ADMIN"));
    }

    private String normalizeContentType(String type) {
        if (type == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported evidence file type");
        String normalized = type.toLowerCase(Locale.ROOT).trim();
        if (!List.of("image/jpeg", "image/png", "application/pdf").contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG, and PDF evidence files are allowed");
        }
        return normalized;
    }

    private String extensionFor(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "application/pdf" -> ".pdf";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported evidence file type");
        };
    }

    private ClaimEvidenceResponse toResponse(ClaimEvidence evidence) {
        return new ClaimEvidenceResponse(evidence.getEvidenceId(), evidence.getFileType(), evidence.getUploadedAt());
    }
}
