package com.app.agriven.repository;

import com.app.agriven.entity.Cart;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    @EntityGraph(attributePaths = {"items", "items.product", "items.product.farmer", "items.product.category"})
    Optional<Cart> findWithItemsByCustomerId(Long customerId);
}
