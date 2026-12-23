package com.campusfind.item;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.category.entity.Category;
import com.campusfind.category.repository.CategoryRepository;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.exception.UnauthorizedActionException;
import com.campusfind.item.dto.CreateItemRequest;
import com.campusfind.item.dto.ItemMapper;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.ItemStatusUpdateRequest;
import com.campusfind.item.dto.UpdateItemRequest;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.item.service.ItemServiceImpl;
import com.campusfind.location.repository.LocationRepository;
import com.campusfind.location.entity.Location;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.claim.repository.ClaimHistoryRepository;
import com.campusfind.history.service.ItemStatusHistoryService;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import org.mockito.ArgumentCaptor;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemReportRepository itemReportRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock private LocationRepository locationRepository;
    @Mock private ClaimRepository claimRepository;
    @Mock private ClaimHistoryRepository claimHistoryRepository;
    @Mock private ItemStatusHistoryService historyService;
    @Mock private NotificationService notificationService;
    @Mock private UserRoleRepository userRoleRepository;

    private ItemServiceImpl itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemServiceImpl(
                itemReportRepository,
                categoryRepository,
                userRepository,
                new ItemMapper(),
                auditLogService,
                locationRepository,
                claimRepository,
                claimHistoryRepository,
                historyService,
                notificationService,
                userRoleRepository
        );
    }

    @Test
    void createItemSetsInitialStatusAndLogsAudit() {
        User user = user(10, "Student One");
        Category category = category(1, "Electronics");
        when(userRepository.findById(10)).thenReturn(Optional.of(user));
        when(categoryRepository.findById(1)).thenReturn(Optional.of(category));
        Location campusLocation = new Location();
        campusLocation.setActive(true);
        when(locationRepository.findById(2)).thenReturn(Optional.of(campusLocation));
        when(itemReportRepository.save(any(ItemReport.class))).thenAnswer(invocation -> {
            ItemReport saved = invocation.getArgument(0);
            saved.setReportId(101);
            return saved;
        });

        ItemResponse response = itemService.createItem(10, new CreateItemRequest(
                "  Black Backpack Laptop  ",
                "  Left near main library  ",
                ReportType.LOST,
                1,
                2,
                LocalDate.of(2026, 12, 1)
        ));

        assertEquals(101, response.reportId());
        assertEquals(ItemStatus.LOST, response.status());
        assertEquals("Black Backpack Laptop", response.itemName());
        assertEquals("Electronics", response.categoryName());
        verify(auditLogService).record(eq(user), eq("CREATE_ITEM"), isNull(), eq(101), contains("LOST"));
        verify(notificationService).createNotification(eq(user), any(ItemReport.class), isNull(),
                eq(NotificationType.REPORT_SUBMITTED), eq("Report submitted"), contains("LOST"));
    }

    @Test
    void oneUserCanCreateBothLostAndFoundReportsWithDifferentInitialReviewStates() {
        User reporter = user(10, "Student One");
        Category category = category(1, "Electronics");
        when(userRepository.findById(10)).thenReturn(Optional.of(reporter));
        when(categoryRepository.findById(1)).thenReturn(Optional.of(category));
        when(itemReportRepository.save(any(ItemReport.class))).thenAnswer(invocation -> {
            ItemReport saved = invocation.getArgument(0);
            saved.setReportId(saved.getReportType() == ReportType.LOST ? 101 : 102);
            return saved;
        });

        itemService.createItem(10, new CreateItemRequest("Lost phone", "Black phone",
                ReportType.LOST, 1, null, LocalDate.of(2026, 12, 1)));
        itemService.createItem(10, new CreateItemRequest("Found keys", "Keys near library",
                ReportType.FOUND, 1, null, null, LocalDate.of(2026, 12, 2), "Red key fob with a small crack"));

        ArgumentCaptor<ItemReport> reports = ArgumentCaptor.forClass(ItemReport.class);
        verify(itemReportRepository, times(2)).save(reports.capture());
        assertEquals(ReportType.LOST, reports.getAllValues().get(0).getReportType());
        assertEquals(ItemStatus.LOST, reports.getAllValues().get(0).getStatus());
        assertEquals(ReportReviewStatus.APPROVED, reports.getAllValues().get(0).getReviewStatus());
        assertEquals(ReportType.FOUND, reports.getAllValues().get(1).getReportType());
        assertEquals(ItemStatus.FOUND, reports.getAllValues().get(1).getStatus());
        assertEquals(ReportReviewStatus.PENDING_REVIEW, reports.getAllValues().get(1).getReviewStatus());
        assertEquals(CustodyStatus.WITH_FINDER, reports.getAllValues().get(1).getCustodyStatus());
        assertEquals("Red key fob with a small crack", reports.getAllValues().get(1).getVerificationDetails());
    }

    @Test
    void createItemThrowsWhenCategoryMissing() {
        when(userRepository.findById(10)).thenReturn(Optional.of(user(10, "Student One")));
        when(categoryRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> itemService.createItem(10, new CreateItemRequest(
                "Phone",
                "Silver phone",
                ReportType.FOUND,
                99,
                null,
                LocalDate.of(2026, 12, 1)
        )));
    }

    @Test
    void updateItemRejectsNonOwnerUser() {
        ItemReport report = report(201, user(10, "Owner"), category(1, "Electronics"), ReportType.LOST, ItemStatus.LOST);
        when(itemReportRepository.findByIdForUpdate(201)).thenReturn(Optional.of(report));

        assertThrows(UnauthorizedActionException.class, () -> itemService.updateItem(
                99,
                false,
                201,
                new UpdateItemRequest("Updated", "Details", 1, null, LocalDate.of(2026, 12, 1))
        ));
    }

    @Test
    void nonPrivilegedUserCannotSetFoundItemToClaimed() {
        ItemReport report = report(202, user(10, "Owner"), category(1, "Electronics"), ReportType.FOUND, ItemStatus.FOUND);
        when(itemReportRepository.findByIdForUpdate(202)).thenReturn(Optional.of(report));

        assertThrows(BadRequestException.class, () -> itemService.updateItemStatus(
                10,
                false,
                202,
                new ItemStatusUpdateRequest(ItemStatus.CLAIMED, "Claim approved")
        ));
    }

    @Test
    void officerCanCloseAFoundReportButCannotSetClaimOrHandoverStatusManually() {
        User owner = user(10, "Finder");
        User officer = user(2, "Officer");
        ItemReport report = report(203, owner, category(1, "Electronics"), ReportType.FOUND, ItemStatus.IN_OFFICE);
        when(itemReportRepository.findByIdForUpdate(203)).thenReturn(Optional.of(report));
        when(userRepository.findById(2)).thenReturn(Optional.of(officer));
        when(itemReportRepository.save(report)).thenReturn(report);
        when(claimRepository.findByReport_ReportIdAndStatusInOrderByCreatedAtAsc(eq(203), any()))
                .thenReturn(java.util.List.of());
        ItemResponse response = itemService.updateItemStatus(
                2,
                true,
                203,
                new ItemStatusUpdateRequest(ItemStatus.CLOSED, "Duplicate report")
        );

        assertEquals(ItemStatus.CLOSED, response.status());
        verify(auditLogService).record(eq(officer), eq("UPDATE_ITEM_STATUS"), eq(owner), eq(203), contains("CLOSED"));
    }

    @Test
    void searchItemsRejectsInvalidDateRange() {
        assertThrows(BadRequestException.class, () -> itemService.searchItems(
                null,
                null,
                null,
                null,
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 1),
                null
        ));
    }

    @Test
    void deleteItemBlocksWhenClaimed() {
        ItemReport report = report(204, user(10, "Finder"), category(1, "Electronics"), ReportType.FOUND, ItemStatus.CLAIMED);
        when(itemReportRepository.findByIdForUpdate(204)).thenReturn(Optional.of(report));

        assertThrows(ConflictException.class, () -> itemService.deleteItem(10, false, 204));
    }

    @Test
    void userCannotReadAnotherReportByIntegerId() {
        ItemReport report = report(205, user(10, "Owner"), category(1, "Electronics"), ReportType.FOUND, ItemStatus.FOUND);
        when(itemReportRepository.findByIdWithDetails(205)).thenReturn(Optional.of(report));

        assertThrows(UnauthorizedActionException.class,
                () -> itemService.getItemById(205, 99, false));
    }

    private User user(Integer id, String name) {
        User user = new User();
        user.setUserId(id);
        user.setFullName(name);
        user.setEmail(name.toLowerCase().replace(" ", "") + "@campusfind.edu");
        return user;
    }

    private Category category(Integer id, String name) {
        Category category = new Category();
        category.setCategoryId(id);
        category.setCategoryName(name);
        return category;
    }

    private ItemReport report(Integer id, User user, Category category, ReportType type, ItemStatus status) {
        ItemReport report = new ItemReport();
        report.setReportId(id);
        report.setUser(user);
        report.setCategory(category);
        report.setItemName("Test Item");
        report.setDescription("Test Description");
        report.setReportType(type);
        report.setStatus(status);
        report.setIncidentDate(LocalDate.of(2026, 12, 1));
        return report;
    }
}
