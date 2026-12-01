package com.app.agriven.service;

import com.app.agriven.dto.request.OrderRequest;
import com.app.agriven.dto.response.OrderResponse;
import com.app.agriven.enums.OrderStatus;

import java.util.List;

public interface OrderService {
    List<OrderResponse> checkout(String customerEmail, OrderRequest request);
    List<OrderResponse> getCustomerOrders(String customerEmail);
    OrderResponse getOrderById(String requesterEmail, Long orderId);
    OrderResponse cancelOrderByCustomer(String customerEmail, Long orderId);
    List<OrderResponse> getFarmerOrders(String farmerEmail);
    OrderResponse updateOrderStatusByFarmer(String farmerEmail, Long orderId, OrderStatus status);
}
