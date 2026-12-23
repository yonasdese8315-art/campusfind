package com.campusfind.user.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.validation.InputNormalizer;
import com.campusfind.user.dto.ChangePasswordRequest;
import com.campusfind.user.dto.UserMapper;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.dto.UserUpdateRequest;
import com.campusfind.user.dto.UserVerificationRequest;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.RoleName;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserRoleId;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.repository.RoleRepository;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           UserRoleRepository userRoleRepository,
                           UserMapper userMapper,
                           PasswordEncoder passwordEncoder,
                           AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(Integer userId) {
        return toUserResponse(findUser(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getUsers() {
        return getUsers(null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getUsers(AccountStatus status, UserType userType) {
        // Use database-level filtering instead of in-memory
        Page<User> page = userRepository.findByFilters(
                status, 
                userType, 
                org.springframework.data.domain.PageRequest.of(0, Integer.MAX_VALUE));
        
        List<User> users = page.getContent();
        if (users.isEmpty()) {
            return List.of();
        }

        List<Integer> userIds = users.stream().map(User::getUserId).toList();
        Map<Integer, List<String>> rolesByUserId = userRoleRepository.findWithRoleByUserIdIn(userIds).stream()
                .collect(Collectors.groupingBy(
                        ur -> ur.getUser().getUserId(),
                        Collectors.mapping(ur -> ur.getRole().getRoleName(), Collectors.toList())
                ));

        return users.stream()
                .map(user -> {
                    List<String> roles = rolesByUserId.getOrDefault(user.getUserId(), List.of())
                            .stream()
                            .distinct()
                            .sorted()
                            .toList();
                    return userMapper.toResponse(user, roles);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> getUsersPage(AccountStatus status, UserType userType, Pageable pageable) {
        // Database-level filtering and pagination
        Page<User> userPage = userRepository.findByFilters(status, userType, pageable);
        
        if (userPage.isEmpty()) {
            return Page.empty(pageable);
        }

        List<Integer> userIds = userPage.getContent().stream()
                .map(User::getUserId)
                .toList();
        
        Map<Integer, List<String>> rolesByUserId = userRoleRepository.findWithRoleByUserIdIn(userIds).stream()
                .collect(Collectors.groupingBy(
                        ur -> ur.getUser().getUserId(),
                        Collectors.mapping(ur -> ur.getRole().getRoleName(), Collectors.toList())
                ));

        return userPage.map(user -> {
            List<String> roles = rolesByUserId.getOrDefault(user.getUserId(), List.of())
                    .stream()
                    .distinct()
                    .sorted()
                    .toList();
            return userMapper.toResponse(user, roles);
        });
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Integer userId, UserUpdateRequest request) {
        User user = findUser(userId);
        user.setFullName(request.fullName().trim());

        if (request.email() != null) {
            if (request.email().isBlank()) {
                throw new BadRequestException("Email must not be blank");
            }
            String normalizedEmail = InputNormalizer.normalizeEmail(request.email());
            if (!Objects.equals(user.getEmail(), normalizedEmail)) {
                if (userRepository.existsByEmail(normalizedEmail)) {
                    throw new ConflictException("Email is already registered");
                }
                user.setEmail(normalizedEmail);
                user.setEmailVerified(false);
            }
        }

        String normalizedPhone = InputNormalizer.blankToNull(request.phone());
        if (!Objects.equals(user.getPhone(), normalizedPhone)) {
            user.setPhone(normalizedPhone);
            user.setPhoneVerified(false);
        }

        if (request.userType() != null && !request.userType().isBlank()) {
            user.setUserType(UserType.fromString(request.userType()));
        }

        return toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void changePassword(Integer userId, ChangePasswordRequest request) {
        User user = findUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must differ from current password");
        }

        // Explicit password validation
        com.campusfind.common.validation.PasswordValidator.validate(request.newPassword());

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        User saved = userRepository.save(user);

        auditLogService.record(
                saved,
                "PASSWORD_CHANGED",
                saved,
                null,
                "User changed account password"
        );
    }

    @Override
    @Transactional
    public UserResponse updateAccountStatus(Integer actorUserId, Integer targetUserId, AccountStatus accountStatus) {
        if (actorUserId != null && actorUserId.equals(targetUserId) && accountStatus != AccountStatus.ACTIVE) {
            throw new BadRequestException("Administrators cannot suspend or deactivate their own account");
        }

        User target = findUser(targetUserId);
        if (accountStatus != AccountStatus.ACTIVE) {
            ensureLastAdminAccessIsPreserved(target);
        }
        AccountStatus previousStatus = target.getAccountStatus();
        target.setAccountStatus(accountStatus);
        User savedTarget = userRepository.save(target);

        User actor = actorUserId != null ? findUser(actorUserId) : savedTarget;
        auditLogService.record(
                actor,
                "UPDATE_USER_STATUS",
                savedTarget,
                null,
                "Changed account status from " + previousStatus + " to " + accountStatus
        );

        return toUserResponse(savedTarget);
    }

    @Override
    @Transactional
    public UserResponse updateUserRoles(Integer actorUserId, Integer targetUserId, Set<RoleName> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            throw new BadRequestException("At least one role is required");
        }
        if (actorUserId != null && actorUserId.equals(targetUserId) && !roleNames.contains(RoleName.ADMIN)) {
            throw new BadRequestException("Administrators cannot remove their own ADMIN role");
        }

        User target = findUser(targetUserId);
        boolean targetIsActiveAdmin = target.getAccountStatus() == AccountStatus.ACTIVE
                && userRoleRepository.findWithRoleByUserId(targetUserId).stream()
                        .anyMatch(assignment -> RoleName.ADMIN.name().equals(assignment.getRole().getRoleName()));
        if (targetIsActiveAdmin && !roleNames.contains(RoleName.ADMIN)) {
            ensureLastAdminAccessIsPreserved(target);
        }
        userRoleRepository.deleteByUserUserId(targetUserId);
        userRoleRepository.flush();

        for (RoleName roleName : roleNames) {
            Role role = findOrCreateRole(roleName);
            UserRole assignment = new UserRole();
            assignment.setId(new UserRoleId(target.getUserId(), role.getRoleId()));
            assignment.setUser(target);
            assignment.setRole(role);
            userRoleRepository.save(assignment);
        }

        List<String> assignedRoles = roleNames.stream()
                .map(RoleName::name)
                .sorted()
                .toList();

        User actor = actorUserId != null ? findUser(actorUserId) : target;
        auditLogService.record(
                actor,
                "UPDATE_USER_ROLES",
                target,
                null,
                "Updated roles to " + String.join(", ", assignedRoles)
        );

        return toUserResponse(target, assignedRoles);
    }

    @Override
    @Transactional
    public UserResponse updateVerification(Integer actorUserId, Integer targetUserId, UserVerificationRequest request) {
        if (request.emailVerified() == null && request.phoneVerified() == null) {
            throw new BadRequestException("At least one of emailVerified or phoneVerified must be provided");
        }

        User target = findUser(targetUserId);
        if (request.emailVerified() != null) {
            target.setEmailVerified(request.emailVerified());
        }
        if (request.phoneVerified() != null) {
            target.setPhoneVerified(request.phoneVerified());
        }

        User savedTarget = userRepository.save(target);
        User actor = actorUserId != null ? findUser(actorUserId) : savedTarget;
        auditLogService.record(
                actor,
                "UPDATE_USER_VERIFICATION",
                savedTarget,
                null,
                "Updated verification: emailVerified=" + savedTarget.isEmailVerified()
                        + ", phoneVerified=" + savedTarget.isPhoneVerified()
        );

        return toUserResponse(savedTarget);
    }

    @Override
    @Transactional
    public Role findOrCreateRole(RoleName roleName) {
        return roleRepository.findByRoleName(roleName.name())
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setRoleName(roleName.name());
                    role.setDescription("System role " + roleName.name());
                    return roleRepository.save(role);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse toUserResponse(User user) {
        List<String> roles = userRoleRepository.findWithRoleByUserId(user.getUserId()).stream()
                .map(assignment -> assignment.getRole().getRoleName())
                .distinct()
                .sorted()
                .toList();
        return toUserResponse(user, roles);
    }

    @Override
    public UserResponse toUserResponse(User user, List<String> roles) {
        return userMapper.toResponse(user, roles);
    }

    private User findUser(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void ensureLastAdminAccessIsPreserved(User target) {
        boolean targetIsActiveAdmin = target.getAccountStatus() == AccountStatus.ACTIVE
                && userRoleRepository.findWithRoleByUserId(target.getUserId()).stream()
                        .anyMatch(assignment -> RoleName.ADMIN.name().equals(assignment.getRole().getRoleName()));
        if (!targetIsActiveAdmin) {
            return;
        }

        roleRepository.findByRoleNameForUpdate(RoleName.ADMIN.name())
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN role is not configured"));
        if (userRoleRepository.countUsersWithRoleAndStatus(RoleName.ADMIN.name(), AccountStatus.ACTIVE) <= 1) {
            throw new BadRequestException("The last active administrator cannot be deactivated or removed");
        }
    }
}
