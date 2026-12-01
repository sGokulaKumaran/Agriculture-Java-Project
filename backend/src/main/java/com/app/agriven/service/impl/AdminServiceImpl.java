package com.app.agriven.service.impl;

import com.app.agriven.dto.request.CategoryRequest;
import com.app.agriven.dto.response.*;
import com.app.agriven.entity.*;
import com.app.agriven.enums.OrderStatus;
import com.app.agriven.enums.UserRole;
import com.app.agriven.exception.BadRequestException;
import com.app.agriven.exception.ResourceNotFoundException;
import com.app.agriven.repository.CategoryRepository;
import com.app.agriven.repository.OrderRepository;
import com.app.agriven.repository.ProductRepository;
import com.app.agriven.repository.UserRepository;
import com.app.agriven.service.AdminService;
import com.app.agriven.util.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderLifecycleHelper orderLifecycleHelper;

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getDashboardStats() {
        List<Order> allOrders = orderRepository.findAll();

        Map<OrderStatus, Long> ordersByStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) {
            ordersByStatus.put(status, 0L);
        }

        BigDecimal totalSales = BigDecimal.ZERO;
        for (Order order : allOrders) {
            ordersByStatus.merge(order.getStatus(), 1L, Long::sum);
            if (order.getStatus() != OrderStatus.CANCELLED) {
                totalSales = totalSales.add(order.getTotalAmount());
            }
        }

        return AdminStatsResponse.builder()
                .totalUsers(userRepository.count())
                .totalFarmers(userRepository.countByRole(UserRole.FARMER))
                .totalCustomers(userRepository.countByRole(UserRole.CUSTOMER))
                .totalProducts(productRepository.count())
                .totalOrders(allOrders.size())
                .totalSales(totalSales)
                .ordersByStatus(ordersByStatus)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public UserResponse updateUserStatus(Long userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() == UserRole.ADMIN) {
            throw new BadRequestException("Cannot change active status of an administrator account");
        }
        user.setActive(active);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new BadRequestException("Category '" + name + "' already exists");
        }
        Category category = Category.builder()
                .name(name)
                .description(TextUtils.trimToNull(request.getDescription()))
                .build();
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long categoryId, CategoryRequest request) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        String name = request.getName().trim();
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(categoryId))
                .ifPresent(existing -> {
                    throw new BadRequestException("Category '" + name + "' already exists");
                });
        category.setName(name);
        category.setDescription(TextUtils.trimToNull(request.getDescription()));
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void deleteCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (productRepository.countByCategoryId(categoryId) > 0) {
            throw new BadRequestException("Cannot delete category while products are assigned to it");
        }
        categoryRepository.delete(category);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ProductResponse updateProductAvailability(Long productId, boolean available) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (available && product.getAvailableQuantity() <= 0) {
            throw new BadRequestException("Cannot mark a zero-stock product as available");
        }
        product.setAvailable(available);
        return ProductResponse.from(productRepository.save(product));
    }

    @Override
    @Transactional
    public void deleteProduct(Long productId) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (productRepository.isReferencedInOrders(productId) || productRepository.isReferencedInCarts(productId)) {
            throw new BadRequestException("Cannot delete product referenced in carts or orders; disable availability instead");
        }
        productRepository.delete(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        orderLifecycleHelper.transitionStatus(order, newStatus);
        return OrderResponse.from(orderRepository.save(order));
    }
}
