package com.e_com_backend.order.dto.request;

import com.e_com_backend.order.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record OrderCreateRequest(
        @NotNull(message = "Product is required.")
        String shippingAddress,

        @NotNull(message = "Product is required.")
        PaymentMethod paymentMethod
) {
}
