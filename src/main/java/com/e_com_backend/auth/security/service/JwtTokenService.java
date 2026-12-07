package com.e_com_backend.auth.security.service;

import com.e_com_backend.auth.entity.RefreshToken;
import com.e_com_backend.auth.entity.User;
import io.jsonwebtoken.Claims;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Duration;

public interface JwtTokenService {
    String generateAccessToken(User user);
    Claims extractClaimsFromToken(String token);
    String getUsernameFromToken(String token);
    boolean isTokenValid(String token, UserDetails userDetails);
    Duration getRemainingLifetime(String token);
}
