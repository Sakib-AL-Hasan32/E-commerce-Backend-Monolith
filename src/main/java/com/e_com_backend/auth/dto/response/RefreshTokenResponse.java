package com.e_com_backend.auth.dto.response;

public record RefreshTokenResponse(
        String accessToken,
        String refreshToken
) {
}
