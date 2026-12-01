package com.app.agriven.dto.response;

import com.app.agriven.entity.Cart;
import com.app.agriven.entity.CartItem;
import com.app.agriven.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartResponse {
    private Long cartId;
    private List<CartItemResponse> items;
    private int totalItems;
    private BigDecimal totalAmount;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItemResponse {
        private Long itemId;
        private Long productId;
        private String productName;
        private Long farmerId;
        private String farmerName;
        private String farmName;
        private String unit;
        private BigDecimal unitPrice;
        private Integer quantity;
        private Integer availableQuantity;
        private boolean available;
        private String imageUrl;
        private BigDecimal subtotal;

        public static CartItemResponse from(CartItem item) {
            Product product = item.getProduct();
            BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            return CartItemResponse.builder()
                    .itemId(item.getId())
                    .productId(product.getId())
                    .productName(product.getName())
                    .farmerId(product.getFarmer().getId())
                    .farmerName(product.getFarmer().getName())
                    .farmName(product.getFarmer().getFarmName())
                    .unit(product.getUnit())
                    .unitPrice(product.getPrice())
                    .quantity(item.getQuantity())
                    .availableQuantity(product.getAvailableQuantity())
                    .available(product.isAvailable())
                    .imageUrl(product.getImageUrl())
                    .subtotal(subtotal)
                    .build();
        }
    }

    public static CartResponse from(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(CartItemResponse::from)
                .toList();

        int totalItems = itemResponses.stream()
                .mapToInt(CartItemResponse::getQuantity)
                .sum();

        BigDecimal totalAmount = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .cartId(cart.getId())
                .items(itemResponses)
                .totalItems(totalItems)
                .totalAmount(totalAmount)
                .build();
    }
}
