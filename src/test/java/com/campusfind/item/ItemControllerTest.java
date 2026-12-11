package com.campusfind.item;

import com.campusfind.common.exception.GlobalExceptionHandler;
import com.campusfind.config.CorsConfig;
import com.campusfind.config.SecurityConfig;
import com.campusfind.item.controller.ItemController;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.service.ItemService;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.security.CustomUserDetailsService;
import com.campusfind.security.JwtAuthenticationFilter;
import com.campusfind.security.JwtService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ItemController.class)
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

    @Test
    void itemsEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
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
                null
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
