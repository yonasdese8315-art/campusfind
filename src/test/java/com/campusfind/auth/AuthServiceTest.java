package com.campusfind.auth;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.auth.dto.AuthResponse;
import com.campusfind.auth.dto.LoginRequest;
import com.campusfind.auth.dto.RegisterRequest;
import com.campusfind.auth.service.AuthServiceImpl;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.security.JwtService;
import com.campusfind.user.dto.UserMapper;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.RoleName;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import com.campusfind.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private UserService userService;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private com.campusfind.security.LoginAttemptService loginAttemptService;
    @Mock
    private com.campusfind.common.validation.EmailValidator emailValidator;
    @Mock
    private com.campusfind.service.EmailService emailService;

    private PasswordEncoder passwordEncoder;
    private AuthServiceImpl authService;
    private UserMapper userMapper;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userMapper = new UserMapper();
        authService = new AuthServiceImpl(
                userRepository,
                userRoleRepository,
                userService,
                passwordEncoder,
                authenticationManager,
                jwtService,
                auditLogService,
                loginAttemptService,
                emailValidator,
                emailService);
    }

    @Test
    void registerValidStudentHashesPasswordAndAssignsUserRoleOnly() {
        RegisterRequest request = new RegisterRequest(
                "  Yonas Dessie  ",
                "Yonas@CampusFind.Edu",
                "StrongPass123!",
                " +251911000000 ",
                "student"
        );

        Role userRole = new Role();
        userRole.setRoleId(1);
        userRole.setRoleName("USER");

        when(emailValidator.validateWithMessage("yonas@campusfind.edu")).thenReturn(null); // Valid email
        when(userRepository.existsByEmail("yonas@campusfind.edu")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            saved.setUserId(10);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });
        when(userService.findOrCreateRole(RoleName.USER)).thenReturn(userRole);
        when(userService.toUserResponse(any(User.class), eq(List.of("USER"))))
                .thenAnswer(inv -> userMapper.toResponse(inv.getArgument(0), inv.getArgument(1)));

        UserResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertEquals("yonas@campusfind.edu", savedUser.getEmail());
        assertEquals("Yonas Dessie", savedUser.getFullName());
        assertEquals(UserType.STUDENT, savedUser.getUserType());
        assertEquals(AccountStatus.ACTIVE, savedUser.getAccountStatus());
        assertFalse(savedUser.isEmailVerified());
        assertFalse(savedUser.isPhoneVerified());
        assertNotEquals("StrongPass123!", savedUser.getPasswordHash());
        assertTrue(passwordEncoder.matches("StrongPass123!", savedUser.getPasswordHash()));

        ArgumentCaptor<UserRole> roleCaptor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(roleCaptor.capture());
        assertEquals("USER", roleCaptor.getValue().getRole().getRoleName());

        verify(auditLogService).record(any(User.class), eq("USER_REGISTERED"), any(User.class), eq(null), any());
        verify(emailService).sendWelcomeEmailAsync("yonas@campusfind.edu", "Yonas Dessie");
        assertEquals(List.of("USER"), response.roles());
        assertEquals(UserType.STUDENT, response.userType());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "dup@campusfind.edu",
                "StrongPass123!",
                null,
                "GUEST"
        );

        when(emailValidator.validateWithMessage("dup@campusfind.edu")).thenReturn(null); // Valid email format
        when(userRepository.existsByEmail("dup@campusfind.edu")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsInvalidUserType() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@campusfind.edu",
                "StrongPass123!",
                null,
                "ADMIN"
        );

        when(emailValidator.validateWithMessage("test@campusfind.edu")).thenReturn(null); // Valid email
        when(userRepository.existsByEmail("test@campusfind.edu")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }
    
    @Test
    void registerRejectsInvalidEmailFormat() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "invalid-email",
                "StrongPass123!",
                null,
                "STUDENT"
        );

        when(emailValidator.validateWithMessage("invalid-email")).thenReturn("Please enter your correct email");

        BadRequestException exception = assertThrows(BadRequestException.class, () -> authService.register(request));
        assertEquals("Please enter your correct email", exception.getMessage());
        verify(userRepository, never()).existsByEmail(any());
        verify(userRepository, never()).save(any());
    }
    
    @Test
    void registerRejectsDisposableEmailDomain() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@tempmail.com",
                "StrongPass123!",
                null,
                "STUDENT"
        );

        when(emailValidator.validateWithMessage("test@tempmail.com"))
                .thenReturn("Disposable email addresses are not allowed");

        BadRequestException exception = assertThrows(BadRequestException.class, () -> authService.register(request));
        assertEquals("Disposable email addresses are not allowed", exception.getMessage());
        verify(userRepository, never()).existsByEmail(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsJwtTokenAndUserDetails() {
        User user = new User();
        user.setUserId(5);
        user.setFullName("Yonas Dessie");
        user.setEmail("yonas@campusfind.edu");
        user.setPasswordHash(passwordEncoder.encode("StrongPass123!"));
        user.setUserType(UserType.STUDENT);
        user.setAccountStatus(AccountStatus.ACTIVE);

        CustomUserDetails principal = new CustomUserDetails(user, List.of("USER"));
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateToken(principal)).thenReturn("jwt-token-value");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);
        when(userService.toUserResponse(user, List.of("USER")))
                .thenReturn(userMapper.toResponse(user, List.of("USER")));

        AuthResponse response = authService.login(new LoginRequest("Yonas@CampusFind.Edu", "StrongPass123!"));

        assertEquals("jwt-token-value", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600000L, response.expiresInMs());
        assertEquals("yonas@campusfind.edu", response.user().email());
    }

    @Test
    void loginPropagatesInvalidCredentials() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () ->
                authService.login(new LoginRequest("yonas@campusfind.edu", "wrong")));
    }
}
