package com.e_com_backend.product.service.impl;

import com.e_com_backend.common.constants.ApiMessages;
import com.e_com_backend.common.constants.PermissionNames;
import com.e_com_backend.common.exception.ResourceAlreadyExistsException;
import com.e_com_backend.common.exception.ResourceNotFound;
import com.e_com_backend.common.response.ApiResponse;
import com.e_com_backend.common.response.PageResponse;
import com.e_com_backend.inventory.entity.Inventory;
import com.e_com_backend.inventory.repository.InventoryRepository;
import com.e_com_backend.product.dto.request.ProductCreateRequest;
import com.e_com_backend.product.dto.request.ProductUpdateRequest;
import com.e_com_backend.product.dto.response.ProductResponse;
import com.e_com_backend.product.entity.Category;
import com.e_com_backend.product.entity.Product;
import com.e_com_backend.product.repository.CategoryRepository;
import com.e_com_backend.product.repository.ProductRepository;
import com.e_com_backend.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.CREATE_PRODUCT + "')")
    @CacheEvict(cacheNames = "productList", allEntries = true)
    public ApiResponse<ProductResponse> create(ProductCreateRequest productCreateRequest) {

        if(productRepository.existsBySku(productCreateRequest.sku())) {
            throw new ResourceAlreadyExistsException(ApiMessages.Error.PRODUCT_ALREADY_EXISTS);
        }

        Category category = categoryRepository.findById(productCreateRequest.categoryId()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.CATEGORY_NOT_FOUND));

        Product product = Product.builder()
                .name(productCreateRequest.name())
                .description(productCreateRequest.description())
                .price(productCreateRequest.price())
                .sku(productCreateRequest.sku())
                .active(productCreateRequest.active())
                .category(category)
                .build();
        Product saved = productRepository.save(product);

        Inventory inventory = Inventory.builder()
                .product(saved)
                .totalQuantity(0)
                .reservedQuantity(0)
                .build();
        inventoryRepository.save(inventory);

        ProductResponse response = mapToResponse(saved);

        return ApiResponse.<ProductResponse>builder()
                .data(response)
                .message(ApiMessages.Success.PRODUCT_CREATED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.VIEW_PRODUCT + "')")
    @Cacheable(cacheNames = "productList", key = "#pageable")
    public ApiResponse<PageResponse<ProductResponse>> getAll(Pageable pageable) {

        Page<Product> page = productRepository.findAll(pageable);
        List<ProductResponse> responses = new ArrayList<>();

        for(Product product : page.getContent()) {
            ProductResponse productResponses = mapToResponse(product);
            responses.add(productResponses);
        }
        PageResponse<ProductResponse> pageResponse = PageResponse.<ProductResponse>builder()
                .content(responses)
                .page(page.getTotalPages())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .prev(page.hasPrevious())
                .next(page.hasNext())
                .build();
        return ApiResponse.<PageResponse<ProductResponse>>builder()
                .data(pageResponse)
                .message(ApiMessages.Success.PRODUCT_FETCHED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.UPDATE_PRODUCT + "')")
    @Caching(
            put = {
                    @CachePut(cacheNames = "product", key = "#id")
    },
            evict = {
                    @CacheEvict(cacheNames = "productList", allEntries = true)
    })
    public ApiResponse<ProductResponse> update(ProductUpdateRequest productUpdateRequest, Long id) {

        Product product = productRepository.findById(id).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.PRODUCT_NOT_FOUND));

        Category category = categoryRepository.findById(productUpdateRequest.categoryId()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.CATEGORY_NOT_FOUND));

        product.setName(productUpdateRequest.name());
        product.setDescription(productUpdateRequest.description());
        product.setPrice(productUpdateRequest.price());
        product.setSku(productUpdateRequest.sku());
        product.setActive(productUpdateRequest.active());
        product.setCategory(category);
        Product saved = productRepository.save(product);

        ProductResponse response = mapToResponse(saved);
        return ApiResponse.<ProductResponse>builder()
                .data(response)
                .message(ApiMessages.Success.PRODUCT_UPDATED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.DELETE_PRODUCT + "')")
    @Caching(evict = {
            @CacheEvict(cacheNames = "product", key = "#id"),
            @CacheEvict(cacheNames = "productList", allEntries = true)
    })
    public ApiResponse<Void> delete(Long id) {
        if(!productRepository.existsById(id)) {
            throw new ResourceNotFound(ApiMessages.Error.PRODUCT_NOT_FOUND);
        }
        productRepository.deleteById(id);
        return ApiResponse.<Void>builder()
                .message(ApiMessages.Success.PRODUCT_DELETED)
                .build();
    }

    private ProductResponse mapToResponse(Product product) {
        Inventory inventory = inventoryRepository.findByProductId(product.getId()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.INVENTORY_NOT_FOUND));

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                inventory.getAvailableQuantity(),
                product.getSku(),
                product.isActive(),
                product.getCategory().getName()
        );
    }
}