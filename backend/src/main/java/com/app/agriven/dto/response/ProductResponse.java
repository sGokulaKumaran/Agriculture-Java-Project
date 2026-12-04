package com.app.agriven.dto.response;

import com.app.agriven.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private Long id;
    private Long farmerId;
    private String farmerName;
    private String farmName;
    private Long categoryId;
    private String categoryName;
    private String name;
    private BigDecimal price;
    private String unit;
    private Integer availableQuantity;
    private String description;
    private String originLocation;
    private String harvestDetails;
    private String imageUrl;
    private boolean available;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductResponse from(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .farmerId(product.getFarmer().getId())
                .farmerName(product.getFarmer().getName())
                .farmName(product.getFarmer().getFarmName())
                .categoryId(product.getCategory().getId())
                .categoryName(product.getCategory().getName())
                .name(product.getName())
                .price(product.getPrice())
                .unit(product.getUnit())
                .availableQuantity(product.getAvailableQuantity())
                .description(product.getDescription())
                .originLocation(product.getOriginLocation())
                .harvestDetails(product.getHarvestDetails())
                .imageUrl(product.getImageUrl())
                .available(product.isAvailable())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
