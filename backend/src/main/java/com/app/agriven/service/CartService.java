package com.app.agriven.service;

import com.app.agriven.dto.request.CartItemRequest;
import com.app.agriven.dto.request.UpdateCartItemRequest;
import com.app.agriven.dto.response.CartResponse;

public interface CartService {
    CartResponse getCart(String customerEmail);
    CartResponse addItem(String customerEmail, CartItemRequest request);
    CartResponse updateItem(String customerEmail, Long itemId, UpdateCartItemRequest request);
    CartResponse removeItem(String customerEmail, Long itemId);
    void clearCart(String customerEmail);
}
