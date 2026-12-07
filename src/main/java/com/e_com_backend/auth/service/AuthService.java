package com.e_com_backend.auth.service;

import com.e_com_backend.auth.dto.request.LoginRequest;
import com.e_com_backend.auth.dto.request.LogoutRequest;
import com.e_com_backend.auth.dto.request.RefreshTokenRequest;
import com.e_com_backend.auth.dto.request.RegisterRequest;
import com.e_com_backend.auth.dto.response.LoginResponse;
import com.e_com_backend.auth.dto.response.RefreshTokenResponse;
import com.e_com_backend.auth.dto.response.RegisterResponse;
import com.e_com_backend.common.response.ApiResponse;

public interface AuthService {
    ApiResponse<RegisterResponse> register(RegisterRequest registerRequest);
    ApiResponse<LoginResponse> login(LoginRequest loginRequest);
    ApiResponse<RefreshTokenResponse> refresh(RefreshTokenRequest refreshTokenRequest);
    ApiResponse<Void> logout(String authorizationHeader, LogoutRequest logoutRequest);
}
