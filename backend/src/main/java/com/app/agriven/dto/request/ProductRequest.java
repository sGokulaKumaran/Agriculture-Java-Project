package com.app.agriven.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
    private String name;

    @NotNull(message = "Category is required")
    private Long categoryId;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than zero")
    private BigDecimal price;

    @NotBlank(message = "Unit is required")
    @Size(max = 30, message = "Unit must be at most 30 characters")
    private String unit;

    @NotNull(message = "Available quantity is required")
    @Min(value = 0, message = "Available quantity cannot be negative")
    private Integer availableQuantity;

    @Size(max = 1200, message = "Description must be at most 1200 characters")
    private String description;

    @Size(max = 150, message = "Origin location must be at most 150 characters")
    private String originLocation;

    @Size(max = 500, message = "Harvest details must be at most 500 characters")
    private String harvestDetails;

    @Size(max = 1000, message = "Image URL must be at most 1000 characters")
    private String imageUrl;

    private Boolean available;
}
