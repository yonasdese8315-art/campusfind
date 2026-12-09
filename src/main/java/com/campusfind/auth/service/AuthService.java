package com.campusfind.auth.service;

import com.campusfind.auth.dto.AuthResponse;
import com.campusfind.auth.dto.LoginRequest;
import com.campusfind.auth.dto.RegisterRequest;
import com.campusfind.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request,
                       HttpServletRequest httpRequest,
                       HttpServletResponse httpResponse);
}
