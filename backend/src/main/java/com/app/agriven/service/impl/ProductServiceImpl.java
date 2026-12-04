package com.app.agriven.service.impl;

import com.app.agriven.dto.request.ProductRequest;
import com.app.agriven.dto.response.ProductResponse;
import com.app.agriven.entity.Category;
import com.app.agriven.entity.Product;
import com.app.agriven.entity.User;
import com.app.agriven.exception.ResourceNotFoundException;
import com.app.agriven.repository.CategoryRepository;
import com.app.agriven.repository.ProductRepository;
import com.app.agriven.repository.UserRepository;
import com.app.agriven.service.ProductService;
import com.app.agriven.util.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> searchCatalog(String search, Long categoryId, boolean availableOnly) {
        String searchPattern = (search == null || search.isBlank())
                ? ""
                : escapeLike(search.trim().toLowerCase());
        return productRepository.searchCatalog(searchPattern, categoryId, availableOnly)
                .stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long productId) {
        Product product = findProductWithDetails(productId);
        return ProductResponse.from(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getFarmerProducts(String farmerEmail) {
        User farmer = findUserByEmail(farmerEmail);
        return productRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId())
                .stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ProductResponse createProduct(String farmerEmail, ProductRequest request) {
        User farmer = findUserByEmail(farmerEmail);
        Category category = findCategory(request.getCategoryId());
        Product product = Product.builder().farmer(farmer).build();
        applyRequest(product, category, request);
        return ProductResponse.from(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(String farmerEmail, Long productId, ProductRequest request) {
        User farmer = findUserByEmail(farmerEmail);
        Product product = findProductWithDetails(productId);
        verifyOwnership(product, farmer);
        Category category = findCategory(request.getCategoryId());
        applyRequest(product, category, request);
        return ProductResponse.from(productRepository.save(product));
    }

    private void applyRequest(Product product, Category category, ProductRequest request) {
        boolean isAvailable = request.getAvailable() != null
                ? request.getAvailable()
                : request.getAvailableQuantity() > 0;

        product.setCategory(category);
        product.setName(request.getName().trim());
        product.setPrice(request.getPrice());
        product.setUnit(request.getUnit().trim());
        product.setAvailableQuantity(request.getAvailableQuantity());
        product.setDescription(TextUtils.trimToNull(request.getDescription()));
        String originLocation = TextUtils.trimToNull(request.getOriginLocation());
        if (originLocation == null && product.getFarmer() != null) {
            originLocation = TextUtils.trimToNull(product.getFarmer().getAddress());
        }
        product.setOriginLocation(originLocation);
        product.setHarvestDetails(TextUtils.trimToNull(request.getHarvestDetails()));
        product.setImageUrl(TextUtils.trimToNull(request.getImageUrl()));
        product.setAvailable(isAvailable && request.getAvailableQuantity() > 0);
    }

    private String escapeLike(String input) {
        return input
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    @Override
    @Transactional
    public void deleteProduct(String farmerEmail, Long productId) {
        User farmer = findUserByEmail(farmerEmail);
        Product product = findProductWithDetails(productId);
        verifyOwnership(product, farmer);
        ProductGuards.deleteIfUnreferenced(productRepository, product);
    }

    private Product findProductWithDetails(Long productId) {
        return productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private void verifyOwnership(Product product, User farmer) {
        if (!product.getFarmer().getId().equals(farmer.getId())) {
            throw new AccessDeniedException("You can only manage your own products");
        }
    }
}
