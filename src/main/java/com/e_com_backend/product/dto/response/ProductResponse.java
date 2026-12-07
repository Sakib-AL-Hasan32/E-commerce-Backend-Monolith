package com.e_com_backend.product.dto.response;

import java.math.BigDecimal;

public record ProductResponse (
        Long id,
        String name,
        String description,
        BigDecimal price,
        Integer quantity,
        String sku,
        boolean active,
        String categoryName
) {
}
