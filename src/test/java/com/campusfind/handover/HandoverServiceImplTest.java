package com.campusfind.handover.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.handover.dto.HandoverRequest;
import com.campusfind.handover.entity.HandoverType;
import com.campusfind.handover.entity.ItemHandover;
import com.campusfind.handover.repository.ItemHandoverRepository;
import com.campusfind.history.service.ItemStatusHistoryService;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.location.entity.Location;
import com.campusfind.location.repository.LocationRepository;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HandoverServiceImplTest {
    @Mock ItemHandoverRepository handoverRepository;
    @Mock ClaimRepository claimRepository;
    @Mock UserRepository userRepository;
    @Mock ItemReportRepository reportRepository;
    @Mock LocationRepository locationRepository;
    @Mock ItemStatusHistoryService historyService;
    @Mock NotificationService notificationService;
    @Mock AuditLogService auditLogService;

    private HandoverServiceImpl service;
    private UUID reportId;

    @BeforeEach
    void setUp() {
        service = new HandoverServiceImpl(handoverRepository, claimRepository, userRepository,
                reportRepository, historyService, notificationService, locationRepository, auditLogService);
        reportId = UUID.randomUUID();
    }

    @Test
    void receivedHandoverRejectsLostReport() {
        ItemReport report = report(ReportType.LOST, ItemStatus.LOST);
        stubBase(report, new Location(), new User());

        assertThrows(ResponseStatusException.class,
                () -> service.recordHandover(receivedRequest(null), 7));
        verify(handoverRepository, never()).save(any());
        verify(auditLogService, never()).recordTargetByIds(any(), any(), any(), any(), any());
    }

    @Test
    void receivedHandoverMustNotContainClaim() {
        ItemReport report = report(ReportType.FOUND, ItemStatus.FOUND);
        stubBase(report, new Location(), new User());

        assertThrows(ResponseStatusException.class,
                () -> service.recordHandover(receivedRequest(UUID.randomUUID()), 7));
        verify(handoverRepository, never()).save(any());
    }

    @Test
    void releasedHandoverRequiresClaimAndVerifiedIdentity() {
        ItemReport report = report(ReportType.FOUND, ItemStatus.CLAIMED);
        stubBase(report, new Location(), new User());

        HandoverRequest noClaim = new HandoverRequest(reportId, null, 1,
                HandoverType.RELEASED, "Officer", "Claimant", true, null);
        assertThrows(ResponseStatusException.class, () -> service.recordHandover(noClaim, 7));

        HandoverRequest unverified = new HandoverRequest(reportId, UUID.randomUUID(), 1,
                HandoverType.RELEASED, "Officer", "Claimant", false, null);
        assertThrows(ResponseStatusException.class, () -> service.recordHandover(unverified, 7));
        verify(claimRepository, never()).findByPublicId(any());
        verify(handoverRepository, never()).save(any());
    }

    @Test
    void releasedHandoverRejectsUnapprovedClaim() {
        ItemReport report = report(ReportType.FOUND, ItemStatus.CLAIMED);
        Location location = location();
        User officer = user(7, "Officer");
        stubBase(report, location, officer);
        UUID claimId = UUID.randomUUID();
        Claim claim = new Claim();
        claim.setStatus(ClaimStatus.PENDING);
        when(claimRepository.findByPublicId(claimId)).thenReturn(Optional.of(claim));

        HandoverRequest request = new HandoverRequest(reportId, claimId, 1,
                HandoverType.RELEASED, "Officer", "Claimant", true, null);
        assertThrows(ResponseStatusException.class, () -> service.recordHandover(request, 7));
        verify(handoverRepository, never()).save(any());
    }

    @Test
    void receiptMovesFoundReportIntoOfficeAndRecordsHistoryAndAudit() {
        User owner = user(4, "Finder");
        User officer = user(7, "Officer");
        ItemReport report = report(ReportType.FOUND, ItemStatus.FOUND);
        report.setUser(owner);
        Location location = location();
        stubBase(report, location, officer);
        when(handoverRepository.save(any(ItemHandover.class))).thenAnswer(invocation -> {
            ItemHandover saved = invocation.getArgument(0);
            saved.setPublicId(UUID.randomUUID());
            saved.setHandoverDate(LocalDateTime.now());
            return saved;
        });

        var result = service.recordHandover(receivedRequest(null), 7);

        assertEquals(HandoverType.RECEIVED, result.handoverType());
        assertEquals(ItemStatus.IN_OFFICE, report.getStatus());
        verify(reportRepository).save(report);
        verify(historyService).record(report, officer, ItemStatus.FOUND, ItemStatus.IN_OFFICE,
                "Found item received by the office");
        verify(auditLogService).recordTargetByIds(eq(7), eq("ITEM_HANDOVER_RECEIVED"), eq("ITEM_HANDOVER"),
                eq(result.publicId().toString()), any());
    }

    @Test
    void releaseRequiresApprovedClaimAndPriorReceiptThenMarksReturned() {
        User owner = user(4, "Finder");
        User claimant = user(5, "Claimant");
        User officer = user(7, "Officer");
        ItemReport report = report(ReportType.FOUND, ItemStatus.CLAIMED);
        report.setUser(owner);
        Location location = location();
        stubBase(report, location, officer);

        UUID claimId = UUID.randomUUID();
        Claim claim = new Claim();
        claim.setClaimId(21);
        claim.setPublicId(claimId);
        claim.setReport(report);
        claim.setClaimant(claimant);
        claim.setStatus(ClaimStatus.APPROVED);
        when(claimRepository.findByPublicId(claimId)).thenReturn(Optional.of(claim));
        when(handoverRepository.existsByClaim_ClaimIdAndHandoverType(21, HandoverType.RELEASED)).thenReturn(false);
        when(handoverRepository.existsByReport_ReportIdAndHandoverType(10, HandoverType.RECEIVED)).thenReturn(true);
        when(handoverRepository.save(any(ItemHandover.class))).thenAnswer(invocation -> {
            ItemHandover saved = invocation.getArgument(0);
            saved.setPublicId(UUID.randomUUID());
            saved.setHandoverDate(LocalDateTime.now());
            return saved;
        });

        HandoverRequest request = new HandoverRequest(reportId, claimId, 1,
                HandoverType.RELEASED, "Officer", "Claimant", true, "ID checked");
        var result = service.recordHandover(request, 7);

        assertEquals(HandoverType.RELEASED, result.handoverType());
        assertEquals(ItemStatus.RETURNED, report.getStatus());
        verify(historyService).record(report, officer, ItemStatus.CLAIMED, ItemStatus.RETURNED,
                "Physical handover completed");
        verify(notificationService).createNotification(eq(claimant), eq(report), eq(claim), any(),
                eq("Item returned"), any());
    }

    private void stubBase(ItemReport report, Location location, User officer) {
        when(reportRepository.findByPublicIdForUpdate(reportId)).thenReturn(Optional.of(report));
        when(locationRepository.findById(1)).thenReturn(Optional.of(location));
        when(userRepository.findById(7)).thenReturn(Optional.of(officer));
    }

    private HandoverRequest receivedRequest(UUID claimId) {
        return new HandoverRequest(reportId, claimId, 1, HandoverType.RECEIVED,
                "Finder", "Officer", false, null);
    }

    private ItemReport report(ReportType type, ItemStatus status) {
        ItemReport report = new ItemReport();
        report.setReportId(10);
        report.setPublicId(reportId);
        report.setItemName("Calculator");
        report.setReportType(type);
        report.setStatus(status);
        report.setReviewStatus(ReportReviewStatus.APPROVED);
        if (type == ReportType.FOUND) {
            report.setCustodyStatus(status == ItemStatus.CLAIMED ? CustodyStatus.RECEIVED_IN_OFFICE
                    : status == ItemStatus.RETURNED ? CustodyStatus.RELEASED : CustodyStatus.WITH_FINDER);
        }
        return report;
    }

    private Location location() {
        Location location = new Location();
        location.setLocationId(1);
        location.setBuildingName("Campus Security Office");
        return location;
    }

    private User user(Integer id, String name) {
        User user = new User();
        user.setUserId(id);
        user.setFullName(name);
        return user;
    }
}
