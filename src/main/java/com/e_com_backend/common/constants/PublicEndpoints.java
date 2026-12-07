package com.e_com_backend.common.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PublicEndpoints {
    public static final String[] PUBLIC_ENDPOINTS = {
            ApiEndpoints.Auth.BASE + ApiEndpoints.Auth.REGISTER,
            ApiEndpoints.Auth.BASE + ApiEndpoints.Auth.LOGIN,
            ApiEndpoints.Auth.BASE + ApiEndpoints.Auth.REFRESH,
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/",
            "/login",
            "/register",
            "/css/**",
            "/js/**",
            "/images/**"
    };
}
