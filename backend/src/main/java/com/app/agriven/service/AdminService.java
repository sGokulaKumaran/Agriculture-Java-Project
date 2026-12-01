package com.app.agriven.service;

import com.app.agriven.dto.request.CategoryRequest;
import com.app.agriven.dto.response.*;
import com.app.agriven.enums.OrderStatus;

import java.util.List;

public interface AdminService {
    AdminStatsResponse getDashboardStats();
    List<UserResponse> getAllUsers();
    UserResponse updateUserStatus(Long userId, boolean active);
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(Long categoryId, CategoryRequest request);
    void deleteCategory(Long categoryId);
    List<ProductResponse> getAllProducts();
    ProductResponse updateProductAvailability(Long productId, boolean available);
    void deleteProduct(Long productId);
    List<OrderResponse> getAllOrders();
    OrderResponse updateOrderStatus(Long orderId, OrderStatus status);
}
