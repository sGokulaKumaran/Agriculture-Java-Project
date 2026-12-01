package com.app.agriven.service;

import com.app.agriven.dto.request.ProductRequest;
import com.app.agriven.dto.response.ProductResponse;

import java.util.List;

public interface ProductService {
    List<ProductResponse> searchCatalog(String search, Long categoryId, boolean availableOnly);
    ProductResponse getProductById(Long productId);
    List<ProductResponse> getFarmerProducts(String farmerEmail);
    ProductResponse createProduct(String farmerEmail, ProductRequest request);
    ProductResponse updateProduct(String farmerEmail, Long productId, ProductRequest request);
    void deleteProduct(String farmerEmail, Long productId);
}
