package com.app.agriven.dto.response;

import com.app.agriven.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminStatsResponse {
    private long totalUsers;
    private long totalFarmers;
    private long totalCustomers;
    private long totalProducts;
    private long totalOrders;
    private BigDecimal totalSales;
    private Map<OrderStatus, Long> ordersByStatus;
}
