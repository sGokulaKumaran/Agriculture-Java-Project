package com.app.agriven.service.impl;

import com.app.agriven.dto.request.OrderRequest;
import com.app.agriven.dto.response.OrderResponse;
import com.app.agriven.entity.*;
import com.app.agriven.enums.OrderStatus;
import com.app.agriven.enums.PaymentMethod;
import com.app.agriven.enums.PaymentStatus;
import com.app.agriven.enums.UserRole;
import com.app.agriven.exception.BadRequestException;
import com.app.agriven.exception.ResourceNotFoundException;
import com.app.agriven.repository.CartRepository;
import com.app.agriven.repository.OrderRepository;
import com.app.agriven.repository.ProductRepository;
import com.app.agriven.repository.UserRepository;
import com.app.agriven.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderLifecycleHelper orderLifecycleHelper;

    @Override
    @Transactional
    public List<OrderResponse> checkout(String customerEmail, OrderRequest request) {
        User customer = findUserByEmail(customerEmail);
        Cart cart = cartRepository.findWithItemsByCustomerId(customer.getId())
                .orElseThrow(() -> new BadRequestException("Your cart is empty"));

        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Your cart is empty");
        }

        // Sort cart items by productId to avoid lock-order deadlocks and lock rows for stock update
        List<CartItem> sortedItems = cart.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        Map<Long, List<CartItem>> itemsByFarmer = new LinkedHashMap<>();
        Map<Long, Product> freshProducts = new HashMap<>();

        for (CartItem cartItem : sortedItems) {
            Product product = orderLifecycleHelper.lockAndRefreshProduct(cartItem.getProduct().getId());

            if (!product.isAvailable() || product.getAvailableQuantity() < cartItem.getQuantity()) {
                throw new BadRequestException(
                        "Insufficient stock for " + product.getName()
                                + " (available: " + product.getAvailableQuantity() + " " + product.getUnit() + ")"
                );
            }

            freshProducts.put(product.getId(), product);
            itemsByFarmer
                    .computeIfAbsent(product.getFarmer().getId(), k -> new ArrayList<>())
                    .add(cartItem);
        }

        String batchId = "BATCH-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        PaymentStatus initialPaymentStatus = request.getPaymentMethod() == PaymentMethod.ONLINE_SIMULATED
                ? PaymentStatus.PAID
                : PaymentStatus.PENDING;

        List<Order> createdOrders = new ArrayList<>();

        for (List<CartItem> farmerItems : itemsByFarmer.values()) {
            User farmer = freshProducts.get(farmerItems.get(0).getProduct().getId()).getFarmer();

            Order order = Order.builder()
                    .orderNumber("VH-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase())
                    .checkoutBatchId(batchId)
                    .customer(customer)
                    .farmer(farmer)
                    .status(OrderStatus.PLACED)
                    .paymentMethod(request.getPaymentMethod())
                    .paymentStatus(initialPaymentStatus)
                    .shippingAddress(request.getShippingAddress().trim())
                    .contactPhone(request.getContactPhone().trim())
                    .totalAmount(BigDecimal.ZERO)
                    .build();

            BigDecimal orderTotal = BigDecimal.ZERO;

            for (CartItem cartItem : farmerItems) {
                Product product = freshProducts.get(cartItem.getProduct().getId());
                int remaining = product.getAvailableQuantity() - cartItem.getQuantity();
                product.setAvailableQuantity(remaining);
                if (remaining == 0) {
                    product.setAvailable(false);
                }
                productRepository.save(product);

                BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
                orderTotal = orderTotal.add(lineTotal);

                order.getItems().add(OrderItem.builder()
                        .order(order)
                        .product(product)
                        .productName(product.getName())
                        .unit(product.getUnit())
                        .quantity(cartItem.getQuantity())
                        .unitPrice(product.getPrice())
                        .lineTotal(lineTotal)
                        .build());
            }

            order.setTotalAmount(orderTotal);
            createdOrders.add(orderRepository.save(order));
        }

        cart.getItems().clear();
        cartRepository.save(cart);

        return createdOrders.stream().map(OrderResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrders(String customerEmail) {
        User customer = findUserByEmail(customerEmail);
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(String requesterEmail, Long orderId) {
        User requester = findUserByEmail(requesterEmail);
        Order order = findOrderWithDetails(orderId);

        boolean isCustomer = order.getCustomer().getId().equals(requester.getId());
        boolean isFarmer = order.getFarmer().getId().equals(requester.getId());
        boolean isAdmin = requester.getRole() == UserRole.ADMIN;

        if (!isCustomer && !isFarmer && !isAdmin) {
            throw new AccessDeniedException("You do not have permission to view this order");
        }

        return OrderResponse.from(order);
    }

    @Override
    @Transactional
    public OrderResponse cancelOrderByCustomer(String customerEmail, Long orderId) {
        User customer = findUserByEmail(customerEmail);
        Order order = findOrderForUpdate(orderId);

        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You can only cancel your own orders");
        }
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new BadRequestException("Only orders in PLACED status can be cancelled");
        }

        orderLifecycleHelper.transitionStatus(order, OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getFarmerOrders(String farmerEmail) {
        User farmer = findUserByEmail(farmerEmail);
        return orderRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId())
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatusByFarmer(String farmerEmail, Long orderId, OrderStatus newStatus) {
        User farmer = findUserByEmail(farmerEmail);
        Order order = findOrderForUpdate(orderId);

        if (!order.getFarmer().getId().equals(farmer.getId())) {
            throw new AccessDeniedException("You can only manage orders for your own products");
        }

        orderLifecycleHelper.transitionStatus(order, newStatus);
        return OrderResponse.from(orderRepository.save(order));
    }

    private Order findOrderWithDetails(Long orderId) {
        return orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private Order findOrderForUpdate(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
