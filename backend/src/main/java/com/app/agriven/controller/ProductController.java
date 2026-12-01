package com.app.agriven.controller;

import com.app.agriven.dto.request.ProductRequest;
import com.app.agriven.dto.response.ApiResponse;
import com.app.agriven.dto.response.ProductResponse;
import com.app.agriven.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> browseProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @RequestParam(required = false) Boolean inStockOnly
    ) {
        boolean onlyAvailable = availableOnly || Boolean.TRUE.equals(inStockOnly);
        return ResponseEntity.ok(ApiResponse.ok(
                "Products fetched",
                productService.searchCatalog(search, categoryId, onlyAvailable)
        ));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Product fetched", productService.getProductById(id)));
    }

    @GetMapping("/farmer/products")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getMyProducts(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Farmer products fetched",
                productService.getFarmerProducts(authentication.getName())
        ));
    }

    @PostMapping("/farmer/products")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            Authentication authentication,
            @Valid @RequestBody ProductRequest request
    ) {
        ProductResponse created = productService.createProduct(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product created", created));
    }

    @PutMapping("/farmer/products/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request
    ) {
        ProductResponse updated = productService.updateProduct(authentication.getName(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Product updated", updated));
    }

    @DeleteMapping("/farmer/products/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            Authentication authentication,
            @PathVariable Long id
    ) {
        productService.deleteProduct(authentication.getName(), id);
        return ResponseEntity.ok(ApiResponse.ok("Product deleted"));
    }
}
