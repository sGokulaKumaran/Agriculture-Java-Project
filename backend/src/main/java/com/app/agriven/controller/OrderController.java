package com.app.agriven.controller;

import com.app.agriven.dto.request.OrderRequest;
import com.app.agriven.dto.request.UpdateOrderStatusRequest;
import com.app.agriven.dto.response.ApiResponse;
import com.app.agriven.dto.response.OrderResponse;
import com.app.agriven.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/orders/checkout")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> checkout(
            Authentication authentication,
            @Valid @RequestBody OrderRequest request
    ) {
        List<OrderResponse> orders = orderService.checkout(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Order placed successfully", orders));
    }

    @GetMapping("/orders/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getMyOrders(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Orders fetched", orderService.getCustomerOrders(authentication.getName())));
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(
            Authentication authentication,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Order fetched", orderService.getOrderById(authentication.getName(), id)));
    }

    @PatchMapping("/orders/{id}/cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            Authentication authentication,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Order cancelled", orderService.cancelOrderByCustomer(authentication.getName(), id)));
    }

    @GetMapping("/farmer/orders")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getFarmerOrders(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Farmer orders fetched", orderService.getFarmerOrders(authentication.getName())));
    }

    @PatchMapping("/farmer/orders/{id}/status")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        OrderResponse updated = orderService.updateOrderStatusByFarmer(authentication.getName(), id, request.getStatus());
        return ResponseEntity.ok(ApiResponse.ok("Order status updated", updated));
    }
}
