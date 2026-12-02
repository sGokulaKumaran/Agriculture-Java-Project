package com.app.agriven.service.impl;

import com.app.agriven.dto.request.CartItemRequest;
import com.app.agriven.dto.request.UpdateCartItemRequest;
import com.app.agriven.dto.response.CartResponse;
import com.app.agriven.entity.Cart;
import com.app.agriven.entity.CartItem;
import com.app.agriven.entity.Product;
import com.app.agriven.entity.User;
import com.app.agriven.exception.BadRequestException;
import com.app.agriven.exception.ResourceNotFoundException;
import com.app.agriven.repository.CartRepository;
import com.app.agriven.repository.ProductRepository;
import com.app.agriven.repository.UserRepository;
import com.app.agriven.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart(String customerEmail) {
        User customer = userRepository.findByEmailIgnoreCase(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return cartRepository.findWithItemsByCustomerId(customer.getId())
                .map(CartResponse::from)
                .orElseGet(() -> CartResponse.builder()
                        .items(List.of())
                        .totalItems(0)
                        .totalAmount(BigDecimal.ZERO)
                        .build());
    }

    @Override
    @Transactional
    public CartResponse addItem(String customerEmail, CartItemRequest request) {
        Cart cart = getOrCreateCart(customerEmail);
        Product product = productRepository.findWithDetailsById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        CartItem existing = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElse(null);

        int newQuantity = (existing != null ? existing.getQuantity() : 0) + request.getQuantity();
        validateStock(product, newQuantity);

        if (existing != null) {
            existing.setQuantity(newQuantity);
        } else {
            cart.getItems().add(CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(newQuantity)
                    .build());
        }

        Cart saved = cartRepository.save(cart);
        return CartResponse.from(saved);
    }

    @Override
    @Transactional
    public CartResponse updateItem(String customerEmail, Long itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCart(customerEmail);
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        int requestedQuantity = request.getQuantity();
        if (requestedQuantity >= item.getQuantity()) {
            validateStock(item.getProduct(), requestedQuantity);
        }
        item.setQuantity(requestedQuantity);

        Cart saved = cartRepository.save(cart);
        return CartResponse.from(saved);
    }

    @Override
    @Transactional
    public CartResponse removeItem(String customerEmail, Long itemId) {
        Cart cart = getOrCreateCart(customerEmail);
        boolean removed = cart.getItems().removeIf(i -> i.getId().equals(itemId));
        if (!removed) {
            throw new ResourceNotFoundException("Cart item not found");
        }
        Cart saved = cartRepository.save(cart);
        return CartResponse.from(saved);
    }

    @Override
    @Transactional
    public void clearCart(String customerEmail) {
        User customer = userRepository.findByEmailIgnoreCase(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        cartRepository.findWithItemsByCustomerId(customer.getId()).ifPresent(cart -> {
            if (!cart.getItems().isEmpty()) {
                cart.getItems().clear();
                cartRepository.save(cart);
            }
        });
    }

    private Cart getOrCreateCart(String customerEmail) {
        User customer = userRepository.findByEmailIgnoreCase(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return cartRepository.findWithItemsByCustomerId(customer.getId())
                .orElseGet(() -> cartRepository.save(Cart.builder().customer(customer).build()));
    }

    private void validateStock(Product product, int requestedQuantity) {
        if (!product.isAvailable() || product.getAvailableQuantity() <= 0) {
            throw new BadRequestException(product.getName() + " is currently out of stock");
        }
        if (requestedQuantity > product.getAvailableQuantity()) {
            throw new BadRequestException(
                    "Only " + product.getAvailableQuantity() + " " + product.getUnit()
                            + " of " + product.getName() + " available"
            );
        }
    }
}
