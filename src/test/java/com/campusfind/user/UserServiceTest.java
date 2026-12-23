package com.campusfind.user;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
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
import com.campusfind.user.service.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private AuditLogService auditLogService;

    private PasswordEncoder passwordEncoder;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userService = new UserServiceImpl(
                userRepository,
                roleRepository,
                userRoleRepository,
                new UserMapper(),
                passwordEncoder,
                auditLogService
        );
    }

    @Test
    void updateProfileResetsVerificationFlagsWhenEmailAndPhoneChange() {
        User user = buildUser(1, "old@campusfind.edu", AccountStatus.ACTIVE);
        user.setPhone("111");
        user.setEmailVerified(true);
        user.setPhoneVerified(true);

        when(userRepository.findById(1)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("new@campusfind.edu")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRoleRepository.findWithRoleByUserId(1)).thenReturn(List.of(buildAssignment(user, "USER")));

        UserResponse updated = userService.updateProfile(1, new UserUpdateRequest(
                "Updated Name",
                "new@campusfind.edu",
                "222",
                "STAFF"
        ));

        assertEquals("Updated Name", updated.fullName());
        assertEquals("new@campusfind.edu", updated.email());
        assertEquals("222", updated.phone());
        assertEquals(UserType.STAFF, updated.userType());
        assertFalse(updated.emailVerified());
        assertFalse(updated.phoneVerified());
    }

    @Test
    void updateProfileRejectsDuplicateEmail() {
        User user = buildUser(1, "old@campusfind.edu", AccountStatus.ACTIVE);
        when(userRepository.findById(1)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("taken@campusfind.edu")).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                userService.updateProfile(1, new UserUpdateRequest("Name", "taken@campusfind.edu", null, null)));
    }

    @Test
    void changePasswordValidatesCurrentPasswordAndHashesNewPassword() {
        User user = buildUser(1, "user@campusfind.edu", AccountStatus.ACTIVE);
        user.setPasswordHash(passwordEncoder.encode("OldPass123!"));

        when(userRepository.findById(1)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(BadRequestException.class, () ->
                userService.changePassword(1, new ChangePasswordRequest("WrongPass!", "NewPass123!")));
        assertThrows(BadRequestException.class, () ->
                userService.changePassword(1, new ChangePasswordRequest("OldPass123!", "OldPass123!")));

        userService.changePassword(1, new ChangePasswordRequest("OldPass123!", "NewPass123!"));

        assertTrue(passwordEncoder.matches("NewPass123!", user.getPasswordHash()));
        verify(auditLogService).record(eq(user), eq("PASSWORD_CHANGED"), eq(user), eq(null), any());
    }

    @Test
    void updateVerificationUpdatesFlagsAndLogsAudit() {
        User admin = buildUser(1, "admin@campusfind.edu", AccountStatus.ACTIVE);
        User external = buildUser(2, "ext@example.com", AccountStatus.ACTIVE);
        external.setUserType(UserType.EXTERNAL);

        when(userRepository.findById(1)).thenReturn(Optional.of(admin));
        when(userRepository.findById(2)).thenReturn(Optional.of(external));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRoleRepository.findWithRoleByUserId(2)).thenReturn(List.of(buildAssignment(external, "USER")));

        UserResponse updated = userService.updateVerification(1, 2, new UserVerificationRequest(true, true));

        assertTrue(updated.emailVerified());
        assertTrue(updated.phoneVerified());
        verify(auditLogService).record(eq(admin), eq("UPDATE_USER_VERIFICATION"), eq(external), eq(null), any());
    }

    @Test
    void getUsersFiltersByStatusAndUserTypeWithBatchRoleFetch() {
        User student = buildUser(1, "s@campusfind.edu", AccountStatus.ACTIVE);
        student.setUserType(UserType.STUDENT);
        User guest = buildUser(2, "g@campusfind.edu", AccountStatus.SUSPENDED);
        guest.setUserType(UserType.GUEST);

        // Mock the new findByFilters method instead of findAll
        org.springframework.data.domain.Page<User> page = 
            new org.springframework.data.domain.PageImpl<>(List.of(guest));
        when(userRepository.findByFilters(
            eq(AccountStatus.SUSPENDED), 
            eq(UserType.GUEST), 
            any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(page);
        
        when(userRoleRepository.findWithRoleByUserIdIn(List.of(2)))
                .thenReturn(List.of(buildAssignment(guest, "USER")));

        List<UserResponse> filtered = userService.getUsers(AccountStatus.SUSPENDED, UserType.GUEST);

        assertEquals(1, filtered.size());
        assertEquals("g@campusfind.edu", filtered.get(0).email());
        assertEquals(List.of("USER"), filtered.get(0).roles());
    }

    @Test
    void adminCannotSuspendOwnAccount() {
        assertThrows(BadRequestException.class, () ->
                userService.updateAccountStatus(1, 1, AccountStatus.SUSPENDED));
    }

    @Test
    void adminCannotRemoveOwnAdminRole() {
        assertThrows(BadRequestException.class, () ->
                userService.updateUserRoles(1, 1, Set.of(RoleName.USER)));
    }

    @Test
    void finalActiveAdminCannotBeDeactivated() {
        User finalAdmin = buildUser(2, "admin@campusfind.edu", AccountStatus.ACTIVE);
        when(userRepository.findById(2)).thenReturn(Optional.of(finalAdmin));
        when(userRoleRepository.findWithRoleByUserId(2))
                .thenReturn(List.of(buildAssignment(finalAdmin, RoleName.ADMIN.name())));
        when(roleRepository.findByRoleNameForUpdate(RoleName.ADMIN.name()))
                .thenReturn(Optional.of(buildRole(3, RoleName.ADMIN.name())));
        when(userRoleRepository.countUsersWithRoleAndStatus(RoleName.ADMIN.name(), AccountStatus.ACTIVE))
                .thenReturn(1L);

        assertThrows(BadRequestException.class,
                () -> userService.updateAccountStatus(1, 2, AccountStatus.SUSPENDED));

        verify(userRepository, org.mockito.Mockito.never()).save(any(User.class));
    }

    @Test
    void finalActiveAdminCannotBeDemoted() {
        User finalAdmin = buildUser(2, "admin@campusfind.edu", AccountStatus.ACTIVE);
        when(userRepository.findById(2)).thenReturn(Optional.of(finalAdmin));
        when(userRoleRepository.findWithRoleByUserId(2))
                .thenReturn(List.of(buildAssignment(finalAdmin, RoleName.ADMIN.name())));
        when(roleRepository.findByRoleNameForUpdate(RoleName.ADMIN.name()))
                .thenReturn(Optional.of(buildRole(3, RoleName.ADMIN.name())));
        when(userRoleRepository.countUsersWithRoleAndStatus(RoleName.ADMIN.name(), AccountStatus.ACTIVE))
                .thenReturn(1L);

        assertThrows(BadRequestException.class,
                () -> userService.updateUserRoles(1, 2, Set.of(RoleName.USER)));

        verify(userRoleRepository, org.mockito.Mockito.never()).deleteByUserUserId(2);
    }

    @Test
    void updateUserRolesReplacesRolesAndWritesAuditLog() {
        User admin = buildUser(1, "admin@campusfind.edu", AccountStatus.ACTIVE);
        User target = buildUser(2, "staff@campusfind.edu", AccountStatus.ACTIVE);

        Role userRole = buildRole(1, "USER");
        Role officerRole = buildRole(2, "OFFICER");

        when(userRepository.findById(1)).thenReturn(Optional.of(admin));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(roleRepository.findByRoleName("USER")).thenReturn(Optional.of(userRole));
        when(roleRepository.findByRoleName("OFFICER")).thenReturn(Optional.of(officerRole));

        UserResponse response = userService.updateUserRoles(1, 2, Set.of(RoleName.USER, RoleName.OFFICER));

        assertEquals(List.of("OFFICER", "USER"), response.roles());
        verify(userRoleRepository).deleteByUserUserId(2);
        verify(auditLogService).record(eq(admin), eq("UPDATE_USER_ROLES"), eq(target), eq(null), any());
    }

    private User buildUser(Integer id, String email, AccountStatus status) {
        User user = new User();
        user.setUserId(id);
        user.setFullName("User " + id);
        user.setEmail(email);
        user.setPasswordHash("hash");
        user.setUserType(UserType.STUDENT);
        user.setAccountStatus(status);
        return user;
    }

    private Role buildRole(Integer id, String name) {
        Role role = new Role();
        role.setRoleId(id);
        role.setRoleName(name);
        return role;
    }

    private UserRole buildAssignment(User user, String roleName) {
        Role role = buildRole(1, roleName);
        UserRole assignment = new UserRole();
        assignment.setId(new UserRoleId(user.getUserId(), role.getRoleId()));
        assignment.setUser(user);
        assignment.setRole(role);
        return assignment;
    }
}
