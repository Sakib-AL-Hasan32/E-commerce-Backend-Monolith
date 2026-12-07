package com.e_com_backend.auth.security.service;

import com.e_com_backend.auth.entity.RefreshToken;
import com.e_com_backend.auth.entity.User;

public interface RefreshTokenService {
    String generateHashToken(String rawToken);
    String generateRefreshToken(User user);
    RefreshToken getValidRefreshToken(String token);
}
