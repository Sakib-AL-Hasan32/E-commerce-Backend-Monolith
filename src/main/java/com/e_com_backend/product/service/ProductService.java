package com.e_com_backend.product.service;

import com.e_com_backend.common.response.ApiResponse;
import com.e_com_backend.common.response.PageResponse;
import com.e_com_backend.product.dto.request.ProductCreateRequest;
import com.e_com_backend.product.dto.request.ProductUpdateRequest;
import com.e_com_backend.product.dto.response.ProductResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {
    ApiResponse<ProductResponse> create(ProductCreateRequest productCreateRequest);
    ApiResponse<PageResponse<ProductResponse>> getAll(Pageable pageable);
    ApiResponse<ProductResponse> update(ProductUpdateRequest productUpdateRequest, Long id);
    ApiResponse<Void> delete(Long id);
}
