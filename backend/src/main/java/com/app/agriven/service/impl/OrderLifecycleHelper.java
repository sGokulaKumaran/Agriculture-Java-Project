package com.app.agriven.service.impl;

import com.app.agriven.entity.Order;
import com.app.agriven.entity.OrderItem;
import com.app.agriven.entity.Product;
import com.app.agriven.enums.OrderStatus;
import com.app.agriven.enums.PaymentMethod;
import com.app.agriven.enums.PaymentStatus;
import com.app.agriven.exception.BadRequestException;
import com.app.agriven.exception.ResourceNotFoundException;
import com.app.agriven.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class OrderLifecycleHelper {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PLACED, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, EnumSet.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class)
    );

    private final ProductRepository productRepository;
    private final EntityManager entityManager;

    public Product lockAndRefreshProduct(Long productId) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        entityManager.refresh(product);
        return product;
    }

    public void transitionStatus(Order order, OrderStatus newStatus) {
        OrderStatus current = order.getStatus();
        if (current == newStatus) {
            return;
        }
        Set<OrderStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(OrderStatus.class));
        if (!allowed.contains(newStatus)) {
            throw new BadRequestException("Invalid status transition from " + current + " to " + newStatus);
        }

        order.setStatus(newStatus);
        if (newStatus == OrderStatus.CANCELLED) {
            restoreStock(order);
        } else if (newStatus == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.COD) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }
    }

    public void restoreStock(Order order) {
        List<OrderItem> sortedItems = order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();
        for (OrderItem item : sortedItems) {
            Product product = lockAndRefreshProduct(item.getProduct().getId());
            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity());
            if (product.getAvailableQuantity() > 0) {
                product.setAvailable(true);
            }
            productRepository.save(product);
        }
    }
}
