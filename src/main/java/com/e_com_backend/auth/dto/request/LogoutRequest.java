package com.e_com_backend.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequest(
        @NotBlank(message = "Refresh token can not be blanked")
        String refreshToken
) {
}
