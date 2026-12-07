package com.e_com_backend.cart.repository;

import com.e_com_backend.cart.entity.Cart;
import com.e_com_backend.cart.entity.CartItem;
import com.e_com_backend.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    Optional<CartItem> findByCartAndProduct(Cart cart, Product product);
    List<CartItem> findByCart(Cart cart);
}
