package com.campusfind.security;

import com.campusfind.audit.controller.AuditLogController;
import com.campusfind.audit.service.AuditLogService;
import com.campusfind.auth.controller.AuthController;
import com.campusfind.auth.service.AuthService;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.GlobalExceptionHandler;
import com.campusfind.config.CorsConfig;
import com.campusfind.config.SecurityConfig;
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
        UserController.class,
        AdminUserController.class,
        AuditLogController.class
})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        PasswordConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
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
    private UserService userService;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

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
    void loginWithInvalidCredentialsReturns401() throws Exception {
        when(authService.login(any(), any(), any()))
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
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void logoutReturns204() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent());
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
