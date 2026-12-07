package com.e_com_backend.product.service;

import com.e_com_backend.common.response.ApiResponse;
import com.e_com_backend.common.response.PageResponse;
import com.e_com_backend.product.dto.request.CategoryCreateRequest;
import com.e_com_backend.product.dto.request.CategoryUpdateRequest;
import com.e_com_backend.product.dto.response.CategoryResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.PathVariable;

public interface CategoryService {
    ApiResponse<CategoryResponse> create(CategoryCreateRequest categoryCreateRequest);
    ApiResponse<PageResponse<CategoryResponse>> getAll(Pageable pageable);
    ApiResponse<CategoryResponse> update (CategoryUpdateRequest categoryUpdateRequest, Long id);
    ApiResponse<Void> delete(Long id);
}
