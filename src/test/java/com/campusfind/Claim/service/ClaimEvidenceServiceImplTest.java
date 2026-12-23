package com.campusfind.claim.service;

import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimEvidenceRepository;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimEvidenceServiceImplTest {
    @Mock ClaimRepository claimRepository;
    @Mock ClaimEvidenceRepository evidenceRepository;
    @Mock UserRepository userRepository;
    @TempDir Path storageDirectory;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void claimantAndAssignedOfficerCanReadEvidenceAndAdminCanReadForOversight() {
        UUID claimId = UUID.randomUUID();
        Claim claim = new Claim();
        claim.setClaimId(77);
        claim.setPublicId(claimId);
        claim.setClaimant(user(2));
        claim.setAssignedOfficer(user(4));
        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        when(claimRepository.findByPublicId(claimId)).thenReturn(Optional.of(claim));
        when(evidenceRepository.findByClaim_ClaimIdOrderByUploadedAtDesc(77)).thenReturn(List.of());
        ClaimEvidenceServiceImpl service = new ClaimEvidenceServiceImpl(claimRepository, evidenceRepository,
                userRepository, storageDirectory.toString());

        authenticate("ROLE_USER");
        List<?> claimantFiles = service.getEvidenceForClaim(claimId, 2);
        assertEquals(0, claimantFiles.size());

        authenticate("ROLE_USER");
        ResponseStatusException anotherClaimant = assertThrows(ResponseStatusException.class,
                () -> service.getEvidenceForClaim(claimId, 3));
        assertEquals(403, anotherClaimant.getStatusCode().value());

        authenticate("ROLE_ADMIN");
        List<?> adminFiles = service.getEvidenceForClaim(claimId, 8);
        assertEquals(0, adminFiles.size());

        authenticate("ROLE_OFFICER");
        List<?> officerFiles = service.getEvidenceForClaim(claimId, 4);
        assertEquals(0, officerFiles.size());

        authenticate("ROLE_OFFICER");
        ResponseStatusException unassignedOfficer = assertThrows(ResponseStatusException.class,
                () -> service.getEvidenceForClaim(claimId, 5));
        assertEquals(403, unassignedOfficer.getStatusCode().value());
        verify(evidenceRepository, times(3)).findByClaim_ClaimIdOrderByUploadedAtDesc(77);
    }

    private void authenticate(String authority) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("test", "secret", authority));
    }

    private User user(Integer id) {
        User user = new User();
        user.setUserId(id);
        return user;
    }
}
