package com.campusfind.item;

import com.campusfind.common.exception.GlobalExceptionHandler;
import com.campusfind.config.CorsConfig;
import com.campusfind.config.SecurityConfig;
import com.campusfind.item.controller.ItemController;
import com.campusfind.item.controller.PublicItemController;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.PublicItemResponse;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.service.ItemService;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.security.CustomUserDetailsService;
import com.campusfind.security.JwtAuthenticationFilter;
import com.campusfind.security.JwtService;
import com.campusfind.security.TokenRevocationService;
import com.campusfind.security.PasswordConfig;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ItemController.class, PublicItemController.class})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        PasswordConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class
})
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ItemService itemService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private TokenRevocationService tokenRevocationService;

    @MockitoBean
    private com.campusfind.security.OAuth2LoginSuccessHandler oauth2LoginSuccessHandler;

    @MockitoBean
    private org.springframework.security.oauth2.client.registration.ClientRegistrationRepository clientRegistrationRepository;

    @Test
    void itemsEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void regularUserCannotListOperationalItemDetails() throws Exception {
        String token = tokenFor(10, "student@campusfind.edu", List.of("USER"));

        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicCatalogSearchPassesSearchAndReportedDateFilters() throws Exception {
        LocalDate reportedFrom = LocalDate.of(2026, 12, 1);
        LocalDate reportedTo = LocalDate.of(2026, 12, 15);
        when(itemService.searchPublicItems(
                eq(ReportType.LOST), eq(ItemStatus.LOST), eq(1), eq(2), isNull(), isNull(),
                eq("wallet"), eq(reportedFrom), eq(reportedTo), isNull()
        )).thenReturn(List.of());

        mockMvc.perform(get("/api/public/items")
                        .param("reportType", "LOST")
                        .param("status", "LOST")
                        .param("categoryId", "1")
                        .param("locationId", "2")
                        .param("keyword", "wallet")
                        .param("reportedFromDate", "2026-12-01")
                        .param("reportedToDate", "2026-12-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        verify(itemService).searchPublicItems(
                eq(ReportType.LOST), eq(ItemStatus.LOST), eq(1), eq(2), isNull(), isNull(),
                eq("wallet"), eq(reportedFrom), eq(reportedTo), isNull()
        );
    }

    @Test
    void publicDetailReturnsMinimizedResponse() throws Exception {
        java.util.UUID publicId = java.util.UUID.randomUUID();
        PublicItemResponse response = new PublicItemResponse(publicId, "Blue backpack", "Small front pocket",
                ReportType.LOST, ItemStatus.LOST, LocalDate.of(2026, 12, 1), "Bags",
                "Polytechnic Campus", "ACADEMIC_BUILDING", "Academic Buildings",
                null, LocalDateTime.now());
        when(itemService.getPublicItemByPublicId(publicId, null)).thenReturn(response);

        mockMvc.perform(get("/api/public/items/" + publicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publicId").value(publicId.toString()))
                .andExpect(jsonPath("$.data.reporterName").doesNotExist())
                .andExpect(jsonPath("$.data.reportId").doesNotExist())
                .andExpect(jsonPath("$.data.roomNumber").doesNotExist());
    }

    @Test
    void publicCatalogSearchIdentifiesTheLoggedInReporterWithoutExposingTheirIdentity() throws Exception {
        String token = tokenFor(10, "student@campusfind.edu", List.of("USER"));
        when(itemService.searchPublicItems(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), eq(10)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/public/items")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(itemService).searchPublicItems(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), eq(10));
    }

    @Test
    void authenticatedUserCanCreateItem() throws Exception {
        String token = tokenFor(10, "student@campusfind.edu", List.of("USER"));
        when(itemService.createItem(eq(10), any())).thenReturn(sampleResponse(101, ReportType.LOST, ItemStatus.LOST));

        mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "itemName": "Scientific Calculator",
                                  "description": "Casio fx-991ES lost in Science Building",
                                  "reportType": "LOST",
                                  "categoryId": 1,
                                  "locationId": 2,
                                  "incidentDate": "2026-12-01"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reportId").value(101))
                .andExpect(jsonPath("$.data.status").value("LOST"));
    }

    @Test
    void createItemRejectsBlankItemName() throws Exception {
        String token = tokenFor(10, "student@campusfind.edu", List.of("USER"));

        mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "itemName": "",
                                  "description": "Valid description",
                                  "reportType": "LOST",
                                  "categoryId": 1,
                                  "incidentDate": "2026-12-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void officerStatusUpdatePassesPrivilegedFlag() throws Exception {
        String token = tokenFor(2, "officer@campusfind.edu", List.of("OFFICER"));
        when(itemService.updateItemStatus(eq(2), eq(true), eq(101), any()))
                .thenReturn(sampleResponse(101, ReportType.FOUND, ItemStatus.CLAIMED));

        mockMvc.perform(patch("/api/items/101/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "CLAIMED",
                                  "reason": "Verified student ID"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLAIMED"));
    }

    @Test
    void adminCannotPerformOfficerItemStatusUpdates() throws Exception {
        String token = tokenFor(3, "admin@campusfind.edu", List.of("ADMIN"));

        mockMvc.perform(patch("/api/items/101/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CLAIMED", "reason": "Approved claim" }
                                """))
                .andExpect(status().isForbidden());

        org.mockito.Mockito.verifyNoInteractions(itemService);
    }

    private ItemResponse sampleResponse(Integer reportId, ReportType reportType, ItemStatus status) {
        return new ItemResponse(
                reportId,
                "Scientific Calculator",
                "Casio fx-991ES lost in Science Building",
                reportType,
                status,
                LocalDate.of(2026, 12, 1),
                1,
                "Electronics",
                2,
                10,
                "Test User",
                LocalDateTime.of(2026, 12, 1, 10, 0),
                null,
                java.util.UUID.randomUUID()
        );
    }

    private String tokenFor(Integer userId, String email, List<String> roles) {
        User user = new User();
        user.setUserId(userId);
        user.setFullName("Test User");
        user.setEmail(email);
        user.setPasswordHash("hashed");
        user.setUserType(UserType.STUDENT);
        user.setAccountStatus(AccountStatus.ACTIVE);
        CustomUserDetails details = new CustomUserDetails(user, roles);
        when(customUserDetailsService.loadUserById(userId)).thenReturn(details);
        return jwtService.generateToken(details);
    }
}
