package com.campusfind.claim.service;

import com.campusfind.claim.dto.ClaimRequest;
import com.campusfind.claim.dto.ClaimReviewRequest;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.entity.ReviewStatus;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimServiceImplTest {
    @Mock ClaimRepository claimRepository;
    @Mock ItemReportRepository reportRepository;
    @Mock UserRepository userRepository;
    @Mock NotificationService notificationService;
    @InjectMocks ClaimServiceImpl service;

    private UUID reportPublicId;
    private ItemReport report;
    private User claimant;

    @BeforeEach void setUp() {
        reportPublicId = UUID.randomUUID();
        report = mock(ItemReport.class);
        claimant = mock(User.class);
        when(report.getPublicId()).thenReturn(reportPublicId);
        when(report.getReportId()).thenReturn(10);
        when(report.getReportType()).thenReturn(ReportType.FOUND);
        when(report.getReviewStatus()).thenReturn(ReviewStatus.APPROVED);
        when(claimant.getPublicId()).thenReturn(UUID.randomUUID());
        when(claimant.getFullName()).thenReturn("Test Claimant");
    }

    @Test void submitClaimCreatesPendingClaimWhenReportIsApprovedFound() {
        when(reportRepository.findAll()).thenReturn(List.of(report));
        when(userRepository.findById(2)).thenReturn(Optional.of(claimant));
        when(claimRepository.existsByReport_ReportIdAndClaimant_UserIdAndStatusIn(eq(10), eq(2), anyCollection())).thenReturn(false);
        when(claimRepository.existsByReport_ReportIdAndStatus(10, ClaimStatus.APPROVED)).thenReturn(false);
        when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> {
            Claim c = inv.getArgument(0); c.setPublicId(UUID.randomUUID()); return c;
        });

        var response = service.submitClaim(reportPublicId, 2, new ClaimRequest(" blue cover "));

        assertEquals(ClaimStatus.PENDING, response.status());
        assertEquals("blue cover", response.verificationAnswer());
        verify(claimRepository).save(argThat(c -> c.getStatus() == ClaimStatus.PENDING && "blue cover".equals(c.getVerificationAnswer())));
    }

    @Test void submitClaimRejectsNonApprovedOrNonFoundReport() {
        when(reportRepository.findAll()).thenReturn(List.of(report));
        when(report.getReviewStatus()).thenReturn(ReviewStatus.PENDING);
        assertThrows(ResponseStatusException.class,
                () -> service.submitClaim(reportPublicId, 2, new ClaimRequest("answer")));
        verifyNoInteractions(userRepository);
        verify(claimRepository, never()).save(any());
    }

    @Test void submitClaimRejectsDuplicateActiveClaim() {
        when(reportRepository.findAll()).thenReturn(List.of(report));
        when(userRepository.findById(2)).thenReturn(Optional.of(claimant));
        when(claimRepository.existsByReport_ReportIdAndClaimant_UserIdAndStatusIn(eq(10), eq(2), anyCollection())).thenReturn(true);
        assertThrows(ResponseStatusException.class,
                () -> service.submitClaim(reportPublicId, 2, new ClaimRequest("answer")));
        verify(claimRepository, never()).save(any());
    }

    @Test void reviewClaimRejectsAlreadyReviewedClaim() {
        Claim claim = mock(Claim.class);
        when(claimRepository.findByPublicId(any())).thenReturn(Optional.of(claim));
        when(claim.getStatus()).thenReturn(ClaimStatus.APPROVED);
        assertThrows(ResponseStatusException.class,
                () -> service.reviewClaim(UUID.randomUUID(), 9, new ClaimReviewRequest(ClaimStatus.REJECTED, null)));
        verifyNoInteractions(notificationService);
    }

    @Test void cancelClaimRejectsClaimOwnedByAnotherUserOrMissingClaim() {
        when(claimRepository.findByPublicIdAndClaimant_UserId(any(), eq(2))).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.cancelClaim(UUID.randomUUID(), 2));
    }
}
