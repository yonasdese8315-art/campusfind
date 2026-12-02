package com.campusfind.service;

import com.campusfind.dto.request.LoginRequest;
import com.campusfind.dto.request.RegisterRequest;
import com.campusfind.dto.response.LoginResponse;
import com.campusfind.dto.response.UserResponse;
import com.campusfind.entity.Role;
import com.campusfind.entity.User;
import com.campusfind.entity.UserRole;
import com.campusfind.entity.UserRoleId;
import com.campusfind.enums.RoleName;
import com.campusfind.repository.RoleRepository;
import com.campusfind.repository.UserRepository;
import com.campusfind.repository.UserRoleRepository;
import com.campusfind.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       UserRoleRepository userRoleRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPhone(blankToNull(request.phone()));
        user.setAffiliation(blankToNull(request.affiliation()));
        user.setAccountStatus("ACTIVE");
        user = userRepository.save(user);

        Role userRole = roleRepository.findByRoleName(RoleName.USER.name())
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setRoleName(RoleName.USER.name());
                    role.setDescription("Registered campus user");
                    return roleRepository.save(role);
                });

        UserRole assignment = new UserRole();
        assignment.setId(new UserRoleId(user.getUserId(), userRole.getRoleId()));
        assignment.setUser(user);
        assignment.setRole(userRole);
        userRoleRepository.save(assignment);

        return toUserResponse(user, List.of(RoleName.USER.name()));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request,
                               HttpServletRequest httpRequest,
                               HttpServletResponse httpResponse) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        normalizeEmail(request.email()),
                        request.password()
                )
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
        contextRepository.saveContext(context, httpRequest, httpResponse);

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        User user = principal.getUser();
        List<String> roles = userRoleRepository.findByUserUserId(user.getUserId()).stream()
                .map(assignment -> assignment.getRole().getRoleName())
                .distinct()
                .toList();

        return new LoginResponse("Login successful", toUserResponse(user, roles));
    }

    private UserResponse toUserResponse(User user, List<String> roles) {
        return new UserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getAffiliation(),
                user.getAccountStatus(),
                user.getCreatedAt(),
                roles
        );
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}