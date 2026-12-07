package com.e_com_backend.inventory.service;

import com.e_com_backend.common.response.ApiResponse;
import com.e_com_backend.common.response.PageResponse;
import com.e_com_backend.inventory.dto.request.InventoryAdjustRequest;
import com.e_com_backend.inventory.dto.request.InventoryQuantityRequest;
import com.e_com_backend.inventory.dto.response.InventoryResponse;
import org.springframework.data.domain.Pageable;

public interface InventoryService {
    ApiResponse<InventoryResponse> increase(InventoryQuantityRequest inventoryQuantityRequest);
    ApiResponse<InventoryResponse> decrease(InventoryQuantityRequest inventoryQuantityRequest);
    ApiResponse<InventoryResponse> reserve(InventoryQuantityRequest inventoryQuantityRequest);
    ApiResponse<InventoryResponse> release(InventoryQuantityRequest inventoryQuantityRequest);
    ApiResponse<PageResponse<InventoryResponse>> getAll(Pageable pageable);
    ApiResponse<InventoryResponse> adjust(InventoryAdjustRequest inventoryAdjustRequest);
}
