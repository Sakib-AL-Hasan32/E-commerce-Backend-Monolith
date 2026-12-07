package com.e_com_backend.cart.service;

import com.e_com_backend.cart.dto.request.CartItemCreateRequest;
import com.e_com_backend.cart.dto.request.CartItemUpdateRequest;
import com.e_com_backend.cart.dto.response.CartResponse;
import com.e_com_backend.common.response.ApiResponse;
import org.springframework.security.core.userdetails.UserDetails;

public interface CartService {
    ApiResponse<CartResponse> addItem(CartItemCreateRequest request, UserDetails userDetails);
    ApiResponse<CartResponse> removeItem(UserDetails userDetails, Long id);
    ApiResponse<CartResponse> getAll(UserDetails userDetails);
    ApiResponse<CartResponse> increaseQuantity(UserDetails userDetails, Long id, CartItemUpdateRequest request);
    ApiResponse<CartResponse> decreaseQuantity(UserDetails userDetails, Long id, CartItemUpdateRequest request);
    ApiResponse<Void> clearCart(UserDetails userDetails);
}
