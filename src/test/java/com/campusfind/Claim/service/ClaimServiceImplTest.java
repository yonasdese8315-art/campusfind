package com.campusfind.claim.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.claim.dto.ClaimRequest;
import com.campusfind.claim.dto.ClaimReviewRequest;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimHistoryRepository;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.history.service.ItemStatusHistoryService;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimServiceImplTest {
    @Mock ClaimRepository claimRepository;
    @Mock ClaimHistoryRepository claimHistoryRepository;
    @Mock ItemReportRepository reportRepository;
    @Mock UserRepository userRepository;
    @Mock NotificationService notificationService;
    @Mock UserRoleRepository userRoleRepository;
    @Mock ItemStatusHistoryService historyService;
    @Mock AuditLogService auditLogService;
    @InjectMocks ClaimServiceImpl service;

    private final UUID reportPublicId = UUID.randomUUID();

    @Test
    void claimantCanSubmitOnlyAfterAnApprovedFoundItemIsReceived() {
        User owner = user(1, "Finder");
        User claimant = user(2, "Claimant");
        ItemReport report = eligibleReport(owner);
        when(reportRepository.findByPublicIdForUpdate(reportPublicId)).thenReturn(Optional.of(report));
        when(userRepository.findById(2)).thenReturn(Optional.of(claimant));
        when(claimRepository.existsByReport_ReportIdAndClaimant_UserIdAndStatusIn(eq(10), eq(2), anyCollection()))
                .thenReturn(false);
        when(claimRepository.existsByReport_ReportIdAndStatus(10, ClaimStatus.APPROVED)).thenReturn(false);
        when(userRoleRepository.findActiveOperators()).thenReturn(List.of());
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> {
            Claim saved = invocation.getArgument(0);
            saved.setPublicId(UUID.randomUUID());
            return saved;
        });

        var response = service.submitClaim(reportPublicId, 2, new ClaimRequest(" blue cover "));

        assertEquals(ClaimStatus.PENDING, response.status());
        assertEquals("blue cover", response.verificationAnswer());
        verify(claimHistoryRepository).save(any());
        verify(notificationService).createNotification(eq(claimant), eq(report), any(Claim.class),
                eq(NotificationType.CLAIM_SUBMITTED), eq("Claim submitted"), anyString());
    }

    @Test
    void claimantCannotClaimBeforePhysicalReceipt() {
        ItemReport report = eligibleReport(user(1, "Finder"));
        report.setStatus(ItemStatus.FOUND);
        report.setCustodyStatus(CustodyStatus.WITH_FINDER);
        when(reportRepository.findByPublicIdForUpdate(reportPublicId)).thenReturn(Optional.of(report));

        assertThrows(ResponseStatusException.class,
                () -> service.submitClaim(reportPublicId, 2, new ClaimRequest("answer")));
        verify(userRepository, never()).findById(2);
        verify(claimRepository, never()).save(any());
    }

    @Test
    void finderCannotClaimTheirOwnFoundReport() {
        User finder = user(1, "Finder");
        ItemReport report = eligibleReport(finder);
        when(reportRepository.findByPublicIdForUpdate(reportPublicId)).thenReturn(Optional.of(report));
        when(userRepository.findById(1)).thenReturn(Optional.of(finder));

        ResponseStatusException denied = assertThrows(ResponseStatusException.class,
                () -> service.submitClaim(reportPublicId, 1, new ClaimRequest("proof")));

        assertEquals(HttpStatus.CONFLICT, denied.getStatusCode());
        verify(claimRepository, never()).save(any());
    }

    @Test
    void twoDifferentUsersCanSubmitCompetingClaimsForOneFoundReport() {
        User finder = user(1, "Finder");
        User firstClaimant = user(2, "First Claimant");
        User secondClaimant = user(3, "Second Claimant");
        ItemReport report = eligibleReport(finder);
        when(reportRepository.findByPublicIdForUpdate(reportPublicId)).thenReturn(Optional.of(report));
        when(userRepository.findById(2)).thenReturn(Optional.of(firstClaimant));
        when(userRepository.findById(3)).thenReturn(Optional.of(secondClaimant));
        when(claimRepository.existsByReport_ReportIdAndClaimant_UserIdAndStatusIn(eq(10), any(), anyCollection()))
                .thenReturn(false);
        when(claimRepository.existsByReport_ReportIdAndStatus(10, ClaimStatus.APPROVED)).thenReturn(false);
        when(userRoleRepository.findActiveOperators()).thenReturn(List.of());
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> {
            Claim saved = invocation.getArgument(0);
            saved.setPublicId(UUID.randomUUID());
            return saved;
        });

        var first = service.submitClaim(reportPublicId, 2, new ClaimRequest("scratch near the camera"));
        var second = service.submitClaim(reportPublicId, 3, new ClaimRequest("blue case and cracked corner"));

        assertEquals(ClaimStatus.PENDING, first.status());
        assertEquals(ClaimStatus.PENDING, second.status());
        verify(claimRepository, org.mockito.Mockito.times(2)).save(any(Claim.class));
    }

    @Test
    void pendingRejectedClosedAndReturnedFoundReportsCannotReceiveClaims() {
        UUID pendingId = UUID.randomUUID();
        UUID rejectedId = UUID.randomUUID();
        UUID closedId = UUID.randomUUID();
        UUID returnedId = UUID.randomUUID();
        ItemReport pending = eligibleReport(user(1, "Finder"));
        pending.setPublicId(pendingId);
        pending.setStatus(ItemStatus.FOUND);
        pending.setReviewStatus(ReportReviewStatus.PENDING_REVIEW);
        pending.setCustodyStatus(CustodyStatus.WITH_FINDER);
        ItemReport rejected = eligibleReport(user(1, "Finder"));
        rejected.setPublicId(rejectedId);
        rejected.setStatus(ItemStatus.CLOSED);
        rejected.setReviewStatus(ReportReviewStatus.REJECTED);
        ItemReport closed = eligibleReport(user(1, "Finder"));
        closed.setPublicId(closedId);
        closed.setStatus(ItemStatus.CLOSED);
        ItemReport returned = eligibleReport(user(1, "Finder"));
        returned.setPublicId(returnedId);
        returned.setStatus(ItemStatus.RETURNED);
        returned.setCustodyStatus(CustodyStatus.RELEASED);
        var reports = java.util.Map.of(pendingId, pending, rejectedId, rejected, closedId, closed, returnedId, returned);
        when(reportRepository.findByPublicIdForUpdate(any(UUID.class)))
                .thenAnswer(invocation -> Optional.ofNullable(reports.get(invocation.getArgument(0))));

        for (UUID reportId : reports.keySet()) {
            assertThrows(ResponseStatusException.class,
                    () -> service.submitClaim(reportId, 2, new ClaimRequest("proof")));
        }
        verify(claimRepository, never()).save(any());
    }

    @Test
    void takeResponsibilityAssignsOnceAndASecondOfficerCannotTakeTheSameClaim() {
        User officer = user(7, "Officer One");
        ItemReport report = eligibleReport(user(1, "Finder"));
        Claim claim = claim(report, user(2, "Claimant"), ClaimStatus.PENDING);
        stubLockedClaim(claim, report);
        when(userRepository.findById(7)).thenReturn(Optional.of(officer));
        when(userRoleRepository.findWithRoleByUserId(7)).thenReturn(List.of(officerRole(officer)));
        when(claimRepository.save(claim)).thenReturn(claim);

        var assigned = service.takeResponsibility(claim.getPublicId(), 7);
        ResponseStatusException secondTake = assertThrows(ResponseStatusException.class,
                () -> service.takeResponsibility(claim.getPublicId(), 7));

        assertEquals(ClaimStatus.ASSIGNED, assigned.status());
        assertEquals(officer.getPublicId(), assigned.assignedOfficerPublicId());
        assertEquals(HttpStatus.CONFLICT, secondTake.getStatusCode());
        verify(claimHistoryRepository).save(any());
        verify(auditLogService).recordTargetByIds(eq(7), eq("CLAIM_ASSIGNED"), eq("CLAIM"), anyString(), anyString());
    }

    @Test
    void officerCannotReviewAClaimAssignedToSomeoneElse() {
        ItemReport report = eligibleReport(user(1, "Finder"));
        User assignedOfficer = user(7, "Assigned Officer");
        Claim claim = claim(report, user(2, "Claimant"), ClaimStatus.UNDER_REVIEW);
        claim.setAssignedOfficer(assignedOfficer);
        stubLockedClaim(claim, report);

        ResponseStatusException denied = assertThrows(ResponseStatusException.class,
                () -> service.reviewClaim(claim.getPublicId(), 8,
                        new ClaimReviewRequest(ClaimStatus.APPROVED, "Verified")));

        assertEquals(HttpStatus.FORBIDDEN, denied.getStatusCode());
        verify(claimRepository, never()).save(any());
    }

    @Test
    void rejectionRequiresARecordedReason() {
        User officer = user(7, "Officer");
        ItemReport report = eligibleReport(user(1, "Finder"));
        Claim claim = claim(report, user(2, "Claimant"), ClaimStatus.UNDER_REVIEW);
        claim.setAssignedOfficer(officer);
        stubLockedClaim(claim, report);
        when(userRepository.findById(7)).thenReturn(Optional.of(officer));
        when(userRoleRepository.findWithRoleByUserId(7)).thenReturn(List.of(officerRole(officer)));

        assertThrows(BadRequestException.class,
                () -> service.reviewClaim(claim.getPublicId(), 7,
                        new ClaimReviewRequest(ClaimStatus.REJECTED, "  ")));
        verify(claimRepository, never()).save(any());
    }

    @Test
    void assignedOfficerApprovalMovesItemToClaimedAndClosesOtherOpenClaims() {
        User owner = user(1, "Finder");
        User claimant = user(2, "Claimant");
        User officer = user(7, "Officer");
        ItemReport report = eligibleReport(owner);
        Claim claim = claim(report, claimant, ClaimStatus.UNDER_REVIEW);
        claim.setAssignedOfficer(officer);
        claim.setClaimId(77);
        stubLockedClaim(claim, report);
        when(userRepository.findById(7)).thenReturn(Optional.of(officer));
        when(userRoleRepository.findWithRoleByUserId(7)).thenReturn(List.of(officerRole(officer)));
        when(claimRepository.existsByReport_ReportIdAndStatus(10, ClaimStatus.APPROVED)).thenReturn(false);
        when(claimRepository.save(claim)).thenReturn(claim);
        when(claimRepository.findByReport_ReportIdAndStatusInAndClaimIdNotOrderByCreatedAtAsc(
                eq(10), anyCollection(), eq(77))).thenReturn(List.of());

        var response = service.reviewClaim(claim.getPublicId(), 7,
                new ClaimReviewRequest(ClaimStatus.APPROVED, "Ownership verified"));

        assertEquals(ClaimStatus.APPROVED, response.status());
        assertEquals(ItemStatus.CLAIMED, report.getStatus());
        assertEquals("Ownership verified", claim.getReviewNote());
        verify(reportRepository).save(report);
        verify(historyService).record(report, officer, ItemStatus.IN_OFFICE, ItemStatus.CLAIMED,
                "Claim approved; item is awaiting physical release");
        verify(claimHistoryRepository).save(any());
        verify(auditLogService).recordTargetByIds(eq(7), eq("CLAIM_APPROVED"), eq("CLAIM"), anyString(), anyString());
        verify(notificationService).createNotification(eq(claimant), eq(report), eq(claim),
                eq(NotificationType.CLAIM_UPDATE), eq("Claim approved"), anyString());
    }

    @Test
    void firstCompetingApprovalWinsAndTheSecondCannotApproveAfterTheItemIsClaimed() {
        User officer = user(7, "Officer");
        ItemReport report = eligibleReport(user(1, "Finder"));
        Claim first = claim(report, user(2, "First Claimant"), ClaimStatus.UNDER_REVIEW);
        first.setClaimId(77);
        first.setAssignedOfficer(officer);
        Claim second = claim(report, user(3, "Second Claimant"), ClaimStatus.UNDER_REVIEW);
        second.setClaimId(78);
        second.setAssignedOfficer(officer);
        UUID secondPublicId = second.getPublicId();
        when(claimRepository.findReportPublicIdByPublicId(first.getPublicId())).thenReturn(Optional.of(reportPublicId));
        when(claimRepository.findReportPublicIdByPublicId(secondPublicId)).thenReturn(Optional.of(reportPublicId));
        when(reportRepository.findByPublicIdForUpdate(reportPublicId)).thenReturn(Optional.of(report));
        when(claimRepository.findByPublicIdForUpdate(first.getPublicId())).thenReturn(Optional.of(first));
        when(claimRepository.findByPublicIdForUpdate(secondPublicId)).thenReturn(Optional.of(second));
        when(userRepository.findById(7)).thenReturn(Optional.of(officer));
        when(userRoleRepository.findWithRoleByUserId(7)).thenReturn(List.of(officerRole(officer)));
        when(claimRepository.existsByReport_ReportIdAndStatus(10, ClaimStatus.APPROVED)).thenReturn(false);
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(claimRepository.findByReport_ReportIdAndStatusInAndClaimIdNotOrderByCreatedAtAsc(
                eq(10), anyCollection(), eq(77))).thenReturn(List.of());

        var approved = service.reviewClaim(first.getPublicId(), 7,
                new ClaimReviewRequest(ClaimStatus.APPROVED, "Ownership verified"));
        ResponseStatusException secondDenied = assertThrows(ResponseStatusException.class,
                () -> service.reviewClaim(secondPublicId, 7,
                        new ClaimReviewRequest(ClaimStatus.APPROVED, "Competing proof reviewed")));

        assertEquals(ClaimStatus.APPROVED, approved.status());
        assertEquals(HttpStatus.CONFLICT, secondDenied.getStatusCode());
        assertEquals(ItemStatus.CLAIMED, report.getStatus());
        assertEquals(ClaimStatus.APPROVED, first.getStatus());
        assertEquals(ClaimStatus.UNDER_REVIEW, second.getStatus());
        verify(claimRepository).save(first);
        verify(claimRepository, never()).save(second);
    }

    @Test
    void rejectingReviewRequestsAdditionalInformationWithReason() {
        User officer = user(7, "Officer");
        ItemReport report = eligibleReport(user(1, "Finder"));
        User claimant = user(2, "Claimant");
        Claim claim = claim(report, claimant, ClaimStatus.UNDER_REVIEW);
        claim.setAssignedOfficer(officer);
        stubLockedClaim(claim, report);
        when(userRepository.findById(7)).thenReturn(Optional.of(officer));
        when(userRoleRepository.findWithRoleByUserId(7)).thenReturn(List.of(officerRole(officer)));
        when(claimRepository.save(claim)).thenReturn(claim);

        var response = service.requestAdditionalInformation(claim.getPublicId(), 7,
                new ClaimReviewRequest(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED, "Provide a serial number"));

        assertEquals(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED, response.status());
        assertEquals("Provide a serial number", response.reviewNote());
        verify(notificationService).createNotification(eq(claimant), eq(report), eq(claim),
                eq(NotificationType.ADDITIONAL_INFORMATION_REQUESTED), eq("More information requested"), anyString());
    }

    private void stubLockedClaim(Claim claim, ItemReport report) {
        when(claimRepository.findReportPublicIdByPublicId(claim.getPublicId())).thenReturn(Optional.of(reportPublicId));
        when(reportRepository.findByPublicIdForUpdate(reportPublicId)).thenReturn(Optional.of(report));
        when(claimRepository.findByPublicIdForUpdate(claim.getPublicId())).thenReturn(Optional.of(claim));
    }

    private ItemReport eligibleReport(User owner) {
        ItemReport report = new ItemReport();
        report.setReportId(10);
        report.setPublicId(reportPublicId);
        report.setUser(owner);
        report.setItemName("Calculator");
        report.setDescription("Silver calculator");
        report.setReportType(ReportType.FOUND);
        report.setStatus(ItemStatus.IN_OFFICE);
        report.setReviewStatus(ReportReviewStatus.APPROVED);
        report.setCustodyStatus(CustodyStatus.RECEIVED_IN_OFFICE);
        report.setIncidentDate(LocalDate.of(2026, 12, 1));
        return report;
    }

    private Claim claim(ItemReport report, User claimant, ClaimStatus status) {
        Claim claim = new Claim();
        claim.setClaimId(77);
        claim.setPublicId(UUID.randomUUID());
        claim.setReport(report);
        claim.setClaimant(claimant);
        claim.setVerificationAnswer("blue cover");
        claim.setStatus(status);
        return claim;
    }

    private UserRole officerRole(User user) {
        Role role = new Role();
        role.setRoleName("OFFICER");
        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(role);
        return userRole;
    }

    private User user(Integer id, String name) {
        User user = new User();
        user.setUserId(id);
        try {
            Field publicId = User.class.getDeclaredField("publicId");
            publicId.setAccessible(true);
            publicId.set(user, UUID.randomUUID());
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
        user.setFullName(name);
        user.setEmail(name.toLowerCase().replace(' ', '.') + "@campusfind.edu");
        user.setUserType(UserType.STAFF);
        user.setAccountStatus(AccountStatus.ACTIVE);
        return user;
    }
}
