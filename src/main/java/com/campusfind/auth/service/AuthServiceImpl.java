package com.campusfind.auth.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.auth.dto.AuthResponse;
import com.campusfind.auth.dto.LoginRequest;
import com.campusfind.auth.dto.RegisterRequest;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.validation.EmailValidator;
import com.campusfind.common.validation.InputNormalizer;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.security.JwtService;
import com.campusfind.security.LoginAttemptService;
import com.campusfind.service.EmailService;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.RoleName;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserRoleId;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import com.campusfind.user.service.UserService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final LoginAttemptService loginAttemptService;
    private final EmailValidator emailValidator;
    private final EmailService emailService;

    public AuthServiceImpl(UserRepository userRepository,
                           UserRoleRepository userRoleRepository,
                           UserService userService,
                           PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager,
                           JwtService jwtService,
                           AuditLogService auditLogService,
                           LoginAttemptService loginAttemptService,
                           EmailValidator emailValidator,
                           EmailService emailService) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
        this.loginAttemptService = loginAttemptService;
        this.emailValidator = emailValidator;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = InputNormalizer.normalizeEmail(request.email());
        
        // Validate email format and domain
        String emailError = emailValidator.validateWithMessage(email);
        if (emailError != null) {
            throw new BadRequestException(emailError);
        }
        
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }

        // Explicit password validation
        com.campusfind.common.validation.PasswordValidator.validate(request.password());

        UserType userType = UserType.fromString(request.userType());

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPhone(InputNormalizer.blankToNull(request.phone()));
        user.setUserType(userType);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);
        user.setPhoneVerified(false);
        user = userRepository.save(user);

        Role userRole = userService.findOrCreateRole(RoleName.USER);

        UserRole assignment = new UserRole();
        assignment.setId(new UserRoleId(user.getUserId(), userRole.getRoleId()));
        assignment.setUser(user);
        assignment.setRole(userRole);
        userRoleRepository.save(assignment);

        auditLogService.record(
                user,
                "USER_REGISTERED",
                user,
                null,
                "Registered account with userType=" + userType
        );

        String welcomeEmail = user.getEmail();
        String welcomeName = user.getFullName();
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    emailService.sendWelcomeEmailAsync(welcomeEmail, welcomeName);
                }
            });
        } else {
            emailService.sendWelcomeEmailAsync(welcomeEmail, welcomeName);
        }

        return userService.toUserResponse(user, List.of(RoleName.USER.name()));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = InputNormalizer.normalizeEmail(request.email());
        
        // Check if account is locked before attempting authentication
        loginAttemptService.checkAccountLock(normalizedEmail);
        
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.password()
                    )
            );

            CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
            String token = jwtService.generateToken(principal);

            List<String> roles = principal.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .map(auth -> auth.startsWith("ROLE_") ? auth.substring(5) : auth)
                    .sorted()
                    .toList();
            UserResponse userResponse = userService.toUserResponse(principal.getUser(), roles);
            
            // Record successful login and clear failed attempts
            loginAttemptService.recordSuccessfulLogin(normalizedEmail);
            
            return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), userResponse);
        } catch (org.springframework.security.core.AuthenticationException authException) {
            // Record failed login attempt
            loginAttemptService.recordFailedAttempt(normalizedEmail);
            throw authException;
        }
    }
}
