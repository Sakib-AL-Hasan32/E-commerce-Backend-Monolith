package com.e_com_backend.order.service;

import com.e_com_backend.common.response.ApiResponse;
import com.e_com_backend.order.dto.request.OrderCreateRequest;
import com.e_com_backend.order.dto.response.OrderResponse;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

public interface OrderService {
    ApiResponse<OrderResponse> placeOrder(UserDetails userDetails, OrderCreateRequest request);
    ApiResponse<Void> cancelOrder(UserDetails userDetails, Long orderId);
    ApiResponse<List<OrderResponse>> getAll(UserDetails userDetails);
}
