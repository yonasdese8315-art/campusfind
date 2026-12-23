package com.campusfind.category;

import com.campusfind.category.controller.AdminCategoryController;
import com.campusfind.category.controller.CategoryController;
import com.campusfind.category.dto.CategoryResponse;
import com.campusfind.category.service.CategoryService;
import com.campusfind.common.exception.GlobalExceptionHandler;
import com.campusfind.config.CorsConfig;
import com.campusfind.config.SecurityConfig;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {CategoryController.class, AdminCategoryController.class})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        PasswordConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class
})
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private TokenRevocationService tokenRevocationService;

    @MockitoBean
    private com.campusfind.security.OAuth2LoginSuccessHandler oauth2LoginSuccessHandler;

    @MockitoBean
    private org.springframework.security.oauth2.client.registration.ClientRegistrationRepository clientRegistrationRepository;

    @Test
    void getCategoriesIsPubliclyAccessible() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(List.of(
                new CategoryResponse(1, "Electronics", "Phones and laptops")
        ));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].categoryName").value("Electronics"));
    }

    @Test
    void createCategoryRequiresAdminRole() throws Exception {
        String userToken = tokenFor(2, "student@campusfind.edu", List.of("USER"));

        mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryName": "Gadgets",
                                  "description": "Campus electronics"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateCategory() throws Exception {
        String adminToken = tokenFor(1, "admin@campusfind.edu", List.of("ADMIN"));
        when(categoryService.createCategory(eq(1), any()))
                .thenReturn(new CategoryResponse(7, "Gadgets", "Campus electronics"));

        mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryName": "Gadgets",
                                  "description": "Campus electronics"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.categoryName").value("Gadgets"));
    }

    @Test
    void adminCanDeleteCategory() throws Exception {
        String adminToken = tokenFor(1, "admin@campusfind.edu", List.of("ADMIN"));

        mockMvc.perform(delete("/api/admin/categories/7")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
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
