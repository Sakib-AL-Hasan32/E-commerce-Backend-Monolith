package com.e_com_backend.auth.service.impl;

import com.e_com_backend.auth.dto.request.LoginRequest;
import com.e_com_backend.auth.dto.request.LogoutRequest;
import com.e_com_backend.auth.dto.request.RefreshTokenRequest;
import com.e_com_backend.auth.dto.request.RegisterRequest;
import com.e_com_backend.auth.dto.response.LoginResponse;
import com.e_com_backend.auth.dto.response.RefreshTokenResponse;
import com.e_com_backend.auth.dto.response.RegisterResponse;
import com.e_com_backend.auth.entity.RefreshToken;
import com.e_com_backend.auth.entity.Role;
import com.e_com_backend.auth.entity.User;
import com.e_com_backend.auth.repository.RefreshTokenRepository;
import com.e_com_backend.auth.repository.RoleRepository;
import com.e_com_backend.auth.repository.UserRepository;
import com.e_com_backend.auth.security.service.JwtTokenService;
import com.e_com_backend.auth.security.service.RefreshTokenService;
import com.e_com_backend.auth.service.AuthService;
import com.e_com_backend.auth.service.TokenBlacklistService;
import com.e_com_backend.common.constants.ApiMessages;
import com.e_com_backend.common.constants.RoleNames;
import com.e_com_backend.common.exception.InvalidTokenException;
import com.e_com_backend.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    public ApiResponse<RegisterResponse> register(RegisterRequest registerRequest) {

        if (userRepository.existsByUsername(registerRequest.username())) {
            throw new IllegalArgumentException(ApiMessages.Error.USER_ALREADY_EXISTS);
        }
        if (userRepository.existsByEmail(registerRequest.email())) {
            throw new IllegalArgumentException(ApiMessages.Error.EMAIL_ALREADY_EXISTS);
        }

        Set<Role> roles = new LinkedHashSet<>();
        Role role = roleRepository.findByName(RoleNames.CUSTOMER)
                .orElseThrow(() -> new IllegalArgumentException(ApiMessages.Error.INVALID_ROLE));
        roles.add(role);

        User user = User.builder()
                .username(registerRequest.username())
                .email(registerRequest.email())
                .password(passwordEncoder.encode(registerRequest.password()))
                .firstName(registerRequest.firstName())
                .lastName(registerRequest.lastName())
                .roles(roles)
                .build();
        userRepository.save(user);

        RegisterResponse response = new RegisterResponse(
                registerRequest.username(),
                registerRequest.email()
        );
        return ApiResponse.<RegisterResponse>builder()
                .data(response)
                .message(ApiMessages.Success.REGISTER_SUCCESS)
                .build();
    }

    @Override
    public ApiResponse<LoginResponse> login(LoginRequest loginRequest) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.username(), loginRequest.password()));
        String username = authentication.getName();

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(ApiMessages.Error.USER_NOT_FOUND));

        String jwtToken = jwtTokenService.generateAccessToken(user);
        String refreshToken = refreshTokenService.generateRefreshToken(user);

        Set<String> roles = new LinkedHashSet<>();
        for(Role role : user.getRoles()) {
            roles.add(role.getName());
        }

        LoginResponse response = new LoginResponse(
                user.getUsername(),
                roles,
                jwtToken,
                refreshToken
        );
        return ApiResponse.<LoginResponse>builder()
                .data(response)
                .message(ApiMessages.Success.LOGIN_SUCCESS)
                .build();
    }

    @Override
    public ApiResponse<RefreshTokenResponse> refresh(RefreshTokenRequest refreshTokenRequest) {

        RefreshToken refreshToken = refreshTokenService.getValidRefreshToken(refreshTokenRequest.refreshToken());
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);

        // Access token revoke.

        User user = refreshToken.getUser();
        String newRefreshToken = refreshTokenService.generateRefreshToken(user);
        String newAccessToken = jwtTokenService.generateAccessToken(user);

        RefreshTokenResponse response = new RefreshTokenResponse(
                newAccessToken,
                newRefreshToken
        );
        return ApiResponse.<RefreshTokenResponse>builder()
                .data(response)
                .message(ApiMessages.Success.TOKEN_REFRESHED)
                .build();
    }

    @Override
    public ApiResponse<Void> logout(String authorizationHeader, LogoutRequest logoutRequest) {
        String accessToken = authorizationHeader.substring("Bearer ".length());
        Duration ttl;
        try {
            ttl = jwtTokenService.getRemainingLifetime(accessToken);
        } catch (RuntimeException exception) {
            throw new InvalidTokenException(ApiMessages.Error.INVALID_TOKEN);
        }

        tokenBlacklistService.blacklist(accessToken, ttl);

        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(refreshTokenService.generateHashToken(logoutRequest.refreshToken())).orElseThrow(() -> new InvalidTokenException(ApiMessages.Error.INVALID_TOKEN));
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);

        return ApiResponse.<Void>builder()
                .message(ApiMessages.Success.LOGOUT_SUCCESS)
                .build();
    }
}