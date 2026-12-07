package com.e_com_backend.cart.service.impl;

import com.e_com_backend.auth.entity.User;
import com.e_com_backend.auth.repository.UserRepository;
import com.e_com_backend.cart.dto.request.CartItemCreateRequest;
import com.e_com_backend.cart.dto.request.CartItemUpdateRequest;
import com.e_com_backend.cart.dto.response.CartItemResponse;
import com.e_com_backend.cart.dto.response.CartResponse;
import com.e_com_backend.cart.entity.Cart;
import com.e_com_backend.cart.entity.CartItem;
import com.e_com_backend.cart.repository.CartItemRepository;
import com.e_com_backend.cart.repository.CartRepository;
import com.e_com_backend.cart.service.CartService;
import com.e_com_backend.common.constants.ApiMessages;
import com.e_com_backend.common.constants.PermissionNames;
import com.e_com_backend.common.exception.ResourceNotFound;
import com.e_com_backend.common.response.ApiResponse;
import com.e_com_backend.inventory.entity.Inventory;
import com.e_com_backend.inventory.repository.InventoryRepository;
import com.e_com_backend.product.entity.Product;
import com.e_com_backend.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.ADD_ITEM_TO_CART + "')")
    @CacheEvict(cacheNames = "cart", allEntries = true)
    public ApiResponse<CartResponse> addItem(CartItemCreateRequest request, UserDetails userDetails) {

        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.USER_NOT_FOUND));

        Cart cart = cartRepository.findByUser(user).orElseGet(() -> {
            Cart newCart = Cart.builder()
                    .user(user)
                    .build();
            return cartRepository.save(newCart);
        });

        Product product = productRepository.findById(request.productId()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.PRODUCT_NOT_FOUND));

        if(!product.isActive()) {
            throw new IllegalArgumentException(ApiMessages.Error.PRODUCT_NOT_ACTIVATED);
        }

        Inventory inventory = inventoryRepository.findByProductId(request.productId()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.INVENTORY_NOT_FOUND));

        if (inventory.getAvailableQuantity() < request.quantity()) {
            throw new IllegalArgumentException(ApiMessages.Error.INSUFFICIENT_QUANTITY);
        }

        Optional<CartItem> cartItem = cartItemRepository.findByCartAndProduct(cart, product);

        // If CartItem Already Exist Then Just Increase The Quantity
        if(cartItem.isPresent()) {
            CartItem existingCartItem = cartItem.get();
            int newQuantity = existingCartItem.getQuantity() + request.quantity();
            if(newQuantity > inventory.getAvailableQuantity()) {
                throw new IllegalArgumentException(ApiMessages.Error.INSUFFICIENT_QUANTITY);
            }
            existingCartItem.setQuantity(newQuantity);
            cartItemRepository.save(existingCartItem);
        } else {
            CartItem newCartItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(request.quantity())
                    .build();
            cartItemRepository.save(newCartItem);
        }

        CartResponse response = mapToResponse(cart);

        return ApiResponse.<CartResponse>builder()
                .data(response)
                .message(ApiMessages.Success.ITEM_ADDED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.REMOVE_ITEM_FROM_CART + "')")
    @CacheEvict(cacheNames = "cart", allEntries = true)
    public ApiResponse<CartResponse> removeItem(UserDetails userDetails, Long id) {

        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.USER_NOT_FOUND));

        Cart cart = cartRepository.findByUser(user).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.CART_NOT_FOUND));

        CartItem cartItem = cartItemRepository.findById(id).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.NOT_FOUND));

        cartItemRepository.delete(cartItem);

        CartResponse response = mapToResponse(cart);

        return ApiResponse.<CartResponse>builder()
                .data(response)
                .message(ApiMessages.Success.ITEM_DELETED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.VIEW_CART + "')")
    @Cacheable(cacheNames = "cart", key = "#userDetails.username")
    public ApiResponse<CartResponse> getAll(UserDetails userDetails) {

        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.USER_NOT_FOUND));

        Cart cart = cartRepository.findByUser(user).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.CART_NOT_FOUND));

        CartResponse response = mapToResponse(cart);

        return ApiResponse.<CartResponse>builder()
                .data(response)
                .message(ApiMessages.Success.CART_FETCHED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.UPDATE_CART + "')")
    @CacheEvict(cacheNames = "cart", allEntries = true)
    public ApiResponse<CartResponse> increaseQuantity(UserDetails userDetails, Long id, CartItemUpdateRequest request) {

        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.USER_NOT_FOUND));

        Cart cart = cartRepository.findByUser(user).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.CART_NOT_FOUND));

        CartItem cartItem = cartItemRepository.findById(id).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.NOT_FOUND));

        cartItem.setQuantity(cartItem.getQuantity() + request.quantity());
        cartItemRepository.save(cartItem);
        CartResponse response = mapToResponse(cart);

        return ApiResponse.<CartResponse>builder()
                .data(response)
                .message(ApiMessages.Success.CART_UPDATED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.UPDATE_CART + "')")
    @CacheEvict(cacheNames = "cart", allEntries = true)
    public ApiResponse<CartResponse> decreaseQuantity(UserDetails userDetails, Long id, CartItemUpdateRequest request) {

        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.USER_NOT_FOUND));

        Cart cart = cartRepository.findByUser(user).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.CART_NOT_FOUND));

        CartItem cartItem = cartItemRepository.findById(id).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.NOT_FOUND));

        cartItem.setQuantity(cartItem.getQuantity() - request.quantity());
        cartItemRepository.save(cartItem);
        CartResponse response = mapToResponse(cart);

        return ApiResponse.<CartResponse>builder()
                .data(response)
                .message(ApiMessages.Success.CART_UPDATED)
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionNames.DELETE_CART + "')")
    @CacheEvict(cacheNames = "cart", allEntries = true)
    public ApiResponse<Void> clearCart(UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.USER_NOT_FOUND));

        Cart cart = cartRepository.findByUser(user).orElseThrow(() -> new ResourceNotFound(ApiMessages.Error.CART_NOT_FOUND));

        cartRepository.delete(cart);

        return ApiResponse.<Void>builder()
                .message(ApiMessages.Success.CART_DELETED)
                .build();
    }

    private CartResponse mapToResponse(Cart cart) {

        BigDecimal totalPrice = BigDecimal.ZERO;
        List<CartItemResponse>  cartItemResponseList = new ArrayList<>();
        List<CartItem> cartItems = cartItemRepository.findByCart(cart);

        for(CartItem item : cartItems) {
            BigDecimal subTotal = item.getProduct()
                    .getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            totalPrice = totalPrice.add(subTotal);

            CartItemResponse cartItemResponse = new CartItemResponse(
                    item.getId(),
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getProduct().getPrice(),
                    item.getQuantity(),
                    subTotal
            );
            cartItemResponseList.add(cartItemResponse);
        }

        return new CartResponse(
                cart.getId(),
                cartItemResponseList,
                totalPrice
        );
    }
}
