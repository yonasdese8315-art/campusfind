package com.campusfind.service;

import com.campusfind.dto.request.UpdateUserRequest;
import com.campusfind.dto.response.UserResponse;
import com.campusfind.entity.User;
import com.campusfind.mapper.UserMapper;
import com.campusfind.repository.UserRepository;
import com.campusfind.repository.UserRoleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository,
                       UserRoleRepository userRoleRepository,
                       UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Integer userId) {
        return toUserResponse(findUser(userId));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsers() {
        return userRepository.findAll().stream()
                .map(this::toUserResponse)
                .toList();
    }

    @Transactional
    public UserResponse updateProfile(Integer userId, UpdateUserRequest request) {
        User user = findUser(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(blankToNull(request.phone()));
        user.setAffiliation(blankToNull(request.affiliation()));
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateAccountStatus(Integer userId, String accountStatus) {
        User user = findUser(userId);
        user.setAccountStatus(accountStatus);
        return toUserResponse(userRepository.save(user));
    }

    private User findUser(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private UserResponse toUserResponse(User user) {
        List<String> roles = userRoleRepository.findByUserUserId(user.getUserId()).stream()
                .map(assignment -> assignment.getRole().getRoleName())
                .distinct()
                .toList();

        return userMapper.toResponse(user, roles);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}