package com.campusfind.security;

import com.campusfind.audit.controller.AuditLogController;
import com.campusfind.audit.service.AuditLogService;
import com.campusfind.auth.controller.AuthController;
import com.campusfind.auth.service.AuthService;
import com.campusfind.claim.controller.ClaimController;
import com.campusfind.claim.service.ClaimService;
import com.campusfind.conversation.controller.ConversationController;
import com.campusfind.conversation.dto.ConversationMemberResponse;
import com.campusfind.conversation.dto.ConversationMessageResponse;
import com.campusfind.conversation.dto.ConversationResponse;
import com.campusfind.conversation.dto.ConversationSummaryResponse;
import com.campusfind.conversation.service.ConversationService;
import com.campusfind.category.controller.AdminCategoryController;
import com.campusfind.category.service.CategoryService;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.GlobalExceptionHandler;
import com.campusfind.common.exception.UnauthorizedActionException;
import com.campusfind.config.CorsConfig;
import com.campusfind.config.SecurityConfig;
import com.campusfind.dashboard.controller.UserHistoryController;
import com.campusfind.dashboard.service.DashboardService;
import com.campusfind.handover.controller.HandoverController;
import com.campusfind.handover.service.HandoverService;
import com.campusfind.location.controller.AdminLocationController;
import com.campusfind.location.service.LocationService;
import com.campusfind.user.controller.AdminUserController;
import com.campusfind.user.controller.UserController;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.RoleName;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthController.class,
        ClaimController.class,
        HandoverController.class,
        AdminCategoryController.class,
        AdminLocationController.class,
        UserController.class,
        AdminUserController.class,
        AuditLogController.class,
        ConversationController.class,
        UserHistoryController.class
})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        PasswordConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        EndpointRateLimiter.class,
        SecurityWebMvcTest.ProtectedProbeController.class
})
class SecurityWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private ClaimService claimService;

    @MockitoBean
    private HandoverService handoverService;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private LocationService locationService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private ConversationService conversationService;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private TokenRevocationService tokenRevocationService;

    @MockitoBean
    private OAuth2LoginSuccessHandler oauth2LoginSuccessHandler;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @MockitoBean
    private com.campusfind.service.EmailVerificationService emailVerificationService;

    @RestController
    static class ProtectedProbeController {
        @GetMapping("/api/officer/claims/pending")
        public String officerClaims() {
            return "ok";
        }
    }

    @Test
    void registerValidUserReturns201() throws Exception {
        UserResponse userResponse = sampleUserResponse(1, "student@campusfind.edu", List.of("USER"));
        when(authService.register(any())).thenReturn(userResponse);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Student One",
                                  "email": "student@campusfind.edu",
                                  "password": "Password123!",
                                  "phone": "0911000000",
                                  "userType": "STUDENT",
                                  "roles": ["ADMIN"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roles[0]").value("USER"));
    }

    @Test
    void registerMissingRequiredFieldsReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student@campusfind.edu",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void registerDuplicateEmailReturns409() throws Exception {
        when(authService.register(any())).thenThrow(new ConflictException("Email is already registered"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Student One",
                                  "email": "student@campusfind.edu",
                                  "password": "Password123!",
                                  "userType": "STUDENT"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void onlyOfficerCanPerformNormalClaimAndHandoverOperations() throws Exception {
        String officerToken = tokenFor(5, "officer@campusfind.edu", List.of("USER", "OFFICER"));
        String adminToken = tokenFor(4, "admin@campusfind.edu", List.of("ADMIN"));
        String userToken = tokenFor(6, "regular-user@campusfind.edu", List.of("USER"));
        when(handoverService.getMyHandovers(5)).thenReturn(List.of());
        when(handoverService.getAllHandovers()).thenReturn(List.of());
        when(claimService.getPendingClaims()).thenReturn(List.of());

        mockMvc.perform(get("/api/handovers/me")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/claims/pending")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/handovers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/handovers/me")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/claims/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/handovers/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/claims/pending")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyOfficersCanDecideClaimsOrRecordPhysicalHandovers() throws Exception {
        String officerToken = tokenFor(7, "operator@campusfind.edu", List.of("USER", "OFFICER"));
        String adminToken = tokenFor(8, "admin@campusfind.edu", List.of("ADMIN"));
        String userToken = tokenFor(9, "student@campusfind.edu", List.of("USER"));
        String claimId = java.util.UUID.randomUUID().toString();

        mockMvc.perform(post("/api/handovers")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reportPublicId":"%s","officeId":1,"handoverType":"RECEIVED","giverName":"Finder","recipientName":"Officer","identityVerified":false}
                                """.formatted(java.util.UUID.randomUUID())))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/handovers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reportPublicId":"%s","officeId":1,"handoverType":"RECEIVED","giverName":"Finder","recipientName":"Admin","identityVerified":false}
                                """.formatted(java.util.UUID.randomUUID())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/handovers")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reportPublicId":"%s","officeId":1,"handoverType":"RECEIVED","giverName":"Finder","recipientName":"User","identityVerified":false}
                                """.formatted(java.util.UUID.randomUUID())))
                .andExpect(status().isForbidden());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/claims/" + claimId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\",\"reviewNote\":\"\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/claims/" + claimId + "/review")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECTED\",\"reviewNote\":\"reason\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/claims/" + claimId + "/review")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\",\"reviewNote\":\"verified\"}"))
                .andExpect(status().isOk());

        verify(claimService).reviewClaim(eq(java.util.UUID.fromString(claimId)), eq(7), any());
    }

    @Test
    void onlyAdminCanManageCategoriesAndCampusLocations() throws Exception {
        String userToken = tokenFor(11, "student@campusfind.edu", List.of("USER"));
        String officerToken = tokenFor(12, "officer@campusfind.edu", List.of("USER", "OFFICER"));
        String adminToken = tokenFor(13, "admin@campusfind.edu", List.of("ADMIN"));
        when(categoryService.getAllCategoriesForAdmin()).thenReturn(List.of());
        when(locationService.getAllLocations()).thenReturn(List.of());

        for (String token : List.of(userToken, officerToken)) {
            mockMvc.perform(get("/api/admin/categories")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/locations")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/locations")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void loginWithInvalidCredentialsReturns401() throws Exception {
        when(authService.login(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student@campusfind.edu",
                                  "password": "WrongPassword"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Incorrect email or password."));
    }

    @Test
    void logoutReturns204AndRevokesBearerToken() throws Exception {
        String userToken = tokenFor(1, "user@campusfind.edu", List.of("USER"));
        when(userService.getUser(1)).thenReturn(sampleUserResponse(1, "user@campusfind.edu", List.of("USER")));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNoContent());

        String revocationKey = jwtService.extractRevocationKey(userToken);
        long expiresAt = jwtService.extractExpirationEpochSeconds(userToken);
        verify(tokenRevocationService).revoke(revocationKey, expiresAt);
        when(tokenRevocationService.isRevoked(revocationKey)).thenReturn(true);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedProfileRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void normalUserCanUpdateProfileAndPasswordButNotEscalateRoleOrAccessAdminOfficer() throws Exception {
        String userToken = tokenFor(1, "user@campusfind.edu", List.of("USER"));
        when(userService.getUser(1)).thenReturn(sampleUserResponse(1, "user@campusfind.edu", List.of("USER")));
        when(userService.updateProfile(eq(1), any()))
                .thenReturn(sampleUserResponse(1, "updated@campusfind.edu", List.of("USER")));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("user@campusfind.edu"));

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Updated User",
                                  "email": "updated@campusfind.edu",
                                  "phone": "0911223344",
                                  "userType": "STAFF",
                                  "roles": ["ADMIN"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("updated@campusfind.edu"))
                .andExpect(jsonPath("$.data.roles[0]").value("USER"));

        mockMvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "OldPassword123!",
                                  "newPassword": "NewPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(userService).changePassword(eq(1), any());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/users/2/roles")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "roles": ["ADMIN"] }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/officer/claims/pending")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void officerCanAccessOfficerEndpointsButNotAdminEndpoints() throws Exception {
        String officerToken = tokenFor(2, "officer@campusfind.edu", List.of("USER", "OFFICER"));

        mockMvc.perform(get("/api/officer/claims/pending")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanManageStatusRolesVerificationAndViewAuditLogs() throws Exception {
        String adminToken = tokenFor(3, "admin@campusfind.edu", List.of("ADMIN"));
        when(userService.updateAccountStatus(3, 2, AccountStatus.SUSPENDED))
                .thenReturn(sampleUserResponse(2, "staff@campusfind.edu", List.of("USER")));
        when(userService.updateUserRoles(eq(3), eq(2), eq(Set.of(RoleName.USER, RoleName.OFFICER))))
                .thenReturn(sampleUserResponse(2, "staff@campusfind.edu", List.of("OFFICER", "USER")));
        when(userService.updateVerification(eq(3), eq(2), any()))
                .thenReturn(sampleUserResponse(2, "staff@campusfind.edu", List.of("USER")));
        when(auditLogService.getAuditLogs(any(), any())).thenReturn(List.of());

        mockMvc.perform(put("/api/admin/users/2/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "accountStatus": "SUSPENDED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(put("/api/admin/users/2/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "roles": ["USER", "OFFICER"] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("OFFICER"));

        mockMvc.perform(put("/api/admin/users/2/verification")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "emailVerified": true, "phoneVerified": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void everyCampusFindRoleCanReadOwnConversationsAndPersonalHistory() throws Exception {
        String userToken = tokenFor(31, "user@campusfind.edu", List.of("USER"));
        String officerToken = tokenFor(32, "officer@campusfind.edu", List.of("OFFICER"));
        String adminToken = tokenFor(33, "admin@campusfind.edu", List.of("ADMIN"));
        when(conversationService.listForUser(any())).thenReturn(List.of());
        when(dashboardService.getMyHistory(any())).thenReturn(List.of());

        for (String token : List.of(userToken, officerToken, adminToken)) {
            mockMvc.perform(get("/api/conversations")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/users/me/history")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/conversations"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/history"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyOfficersCanCreateCaseConversations() throws Exception {
        String userToken = tokenFor(31, "user@campusfind.edu", List.of("USER"));
        String officerToken = tokenFor(32, "officer@campusfind.edu", List.of("OFFICER"));
        String adminToken = tokenFor(33, "admin@campusfind.edu", List.of("ADMIN"));
        String request = """
                {
                  "claimId": "%s",
                  "itemReportId": null,
                  "message": "Please review this case."
                }
                """.formatted(java.util.UUID.randomUUID());

        mockMvc.perform(post("/api/conversations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/conversations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/conversations")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());
    }

    @Test
    void conversationResponsesExposeOnlyParticipantNamesAndRoles() throws Exception {
        String officerToken = tokenFor(32, "officer@campusfind.edu", List.of("OFFICER"));
        java.util.UUID conversationId = java.util.UUID.randomUUID();
        java.util.UUID officerPublicId = java.util.UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationMemberResponse officerMember = new ConversationMemberResponse(
                officerPublicId, "Officer One", "OFFICER");
        ConversationMemberResponse claimantMember = new ConversationMemberResponse(
                null, "Claimant One", "USER");
        ConversationSummaryResponse summary = new ConversationSummaryResponse(
                conversationId, List.of(officerMember, claimantMember), "Item details", now);
        ConversationMessageResponse message = new ConversationMessageResponse(
                100L, null, "Claimant One", "USER", "I can describe the item.", now);
        ConversationResponse detail = new ConversationResponse(
                conversationId, now, now, List.of(officerMember, claimantMember), List.of(message));
        when(conversationService.listForUser(32)).thenReturn(List.of(summary));
        when(conversationService.get(conversationId, 32)).thenReturn(detail);

        mockMvc.perform(get("/api/conversations")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].members[1].fullName").value("Claimant One"))
                .andExpect(jsonPath("$[0].members[1].roleSnapshot").value("USER"))
                .andExpect(jsonPath("$[0].members[1].userPublicId")
                        .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$[0].members[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].members[1].email").doesNotExist())
                .andExpect(jsonPath("$[0].members[1].phone").doesNotExist())
                .andExpect(jsonPath("$[0].members[1].studentId").doesNotExist());

        mockMvc.perform(get("/api/conversations/" + conversationId)
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[1].email").doesNotExist())
                .andExpect(jsonPath("$.members[1].phone").doesNotExist())
                .andExpect(jsonPath("$.members[1].studentId").doesNotExist())
                .andExpect(jsonPath("$.members[1].userPublicId")
                        .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.messages[0].senderPublicId")
                        .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.messages[0].senderEmail").doesNotExist())
                .andExpect(jsonPath("$.messages[0].senderPhone").doesNotExist());
    }

    @Test
    void conversationNonMemberGetsGenericForbiddenResponse() throws Exception {
        String userToken = tokenFor(99, "user@campusfind.edu", List.of("USER"));
        java.util.UUID conversationId = java.util.UUID.randomUUID();
        when(conversationService.get(conversationId, 99))
                .thenThrow(new UnauthorizedActionException("Access denied"));

        mockMvc.perform(get("/api/conversations/" + conversationId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    private String tokenFor(Integer userId, String email, List<String> roles) {
        User user = new User();
        user.setUserId(userId);
        user.setFullName("User " + userId);
        user.setEmail(email);
        user.setPasswordHash("hashed");
        user.setUserType(UserType.STAFF);
        user.setAccountStatus(AccountStatus.ACTIVE);

        CustomUserDetails details = new CustomUserDetails(user, roles);
        when(customUserDetailsService.loadUserByUsername(email)).thenReturn(details);
        when(customUserDetailsService.loadUserById(userId)).thenReturn(details);
        return jwtService.generateToken(details);
    }

    private UserResponse sampleUserResponse(Integer userId, String email, List<String> roles) {
        return new UserResponse(
                userId,
                java.util.UUID.randomUUID(),
                "Sample User",
                email,
                "0911000000",
                UserType.STUDENT,
                AccountStatus.ACTIVE,
                false,
                false,
                LocalDateTime.now(),
                roles
        );
    }
}
