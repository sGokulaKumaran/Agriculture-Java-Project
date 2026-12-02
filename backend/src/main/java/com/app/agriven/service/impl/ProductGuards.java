package com.app.agriven.service.impl;

import com.app.agriven.entity.Product;
import com.app.agriven.exception.BadRequestException;
import com.app.agriven.repository.ProductRepository;

final class ProductGuards {

    private ProductGuards() {
    }

    static void deleteIfUnreferenced(ProductRepository productRepository, Product product) {
        Long productId = product.getId();
        if (productRepository.isReferencedInOrders(productId) || productRepository.isReferencedInCarts(productId)) {
            throw new BadRequestException("Cannot delete product referenced in carts or orders; disable availability instead");
        }
        productRepository.delete(product);
    }
}
