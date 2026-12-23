package com.campusfind.security;

import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserRoleId;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserRoleRepository userRoleRepository;

    private CustomUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        userDetailsService = new CustomUserDetailsService(userRepository, userRoleRepository);
    }

    @Test
    void loadUserByUsernameNormalizesEmailAndMapsRoleAuthorities() {
        User user = new User();
        user.setUserId(7);
        user.setEmail("officer@campusfind.edu");
        user.setPasswordHash("hashed");
        user.setAccountStatus(AccountStatus.ACTIVE);

        when(userRepository.findByEmail("officer@campusfind.edu")).thenReturn(Optional.of(user));
        when(userRoleRepository.findWithRoleByUserId(7)).thenReturn(List.of(
                assignment(user, 1, "USER"),
                assignment(user, 2, "OFFICER")
        ));

        UserDetails details = userDetailsService.loadUserByUsername("  OFFICER@CampusFind.Edu ");

        Set<String> authorities = details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        assertEquals(Set.of("ROLE_USER", "ROLE_OFFICER"), authorities);
        assertTrue(details.isEnabled());
        assertTrue(details.isAccountNonLocked());
    }

    @Test
    void loadUserByIdReflectsInactiveAndSuspendedStates() {
        User suspended = new User();
        suspended.setUserId(8);
        suspended.setEmail("susp@campusfind.edu");
        suspended.setPasswordHash("hashed");
        suspended.setAccountStatus(AccountStatus.SUSPENDED);

        when(userRepository.findById(8)).thenReturn(Optional.of(suspended));
        when(userRoleRepository.findWithRoleByUserId(8)).thenReturn(List.of());

        UserDetails suspendedDetails = userDetailsService.loadUserById(8);
        assertFalse(suspendedDetails.isAccountNonLocked());
        assertFalse(suspendedDetails.isEnabled());

        suspended.setAccountStatus(AccountStatus.INACTIVE);
        UserDetails inactiveDetails = userDetailsService.loadUserById(8);
        assertTrue(inactiveDetails.isAccountNonLocked());
        assertFalse(inactiveDetails.isEnabled());
    }

    @Test
    void adminReceivesOnlyItsAssignedAuthority() {
        User admin = new User();
        admin.setUserId(9);
        admin.setEmail("admin@campusfind.edu");
        admin.setPasswordHash("hashed");
        admin.setAccountStatus(AccountStatus.ACTIVE);
        when(userRepository.findById(9)).thenReturn(Optional.of(admin));
        when(userRoleRepository.findWithRoleByUserId(9)).thenReturn(List.of(assignment(admin, 3, "ADMIN")));

        UserDetails details = userDetailsService.loadUserById(9);
        Set<String> authorities = details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        assertEquals(Set.of("ROLE_ADMIN"), authorities);
    }

    @Test
    void throwsWhenUserDoesNotExist() {
        when(userRepository.findByEmail("missing@campusfind.edu")).thenReturn(Optional.empty());
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("missing@campusfind.edu"));
        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserById(99));
    }

    private UserRole assignment(User user, Integer roleId, String roleName) {
        Role role = new Role();
        role.setRoleId(roleId);
        role.setRoleName(roleName);
        UserRole ur = new UserRole();
        ur.setId(new UserRoleId(user.getUserId(), roleId));
        ur.setUser(user);
        ur.setRole(role);
        return ur;
    }
}
