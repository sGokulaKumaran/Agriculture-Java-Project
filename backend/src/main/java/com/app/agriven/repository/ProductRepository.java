package com.app.agriven.repository;

import com.app.agriven.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = {"farmer", "category"})
    @Query("""
            SELECT p FROM Product p
            WHERE (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:searchPattern = '' OR LOWER(p.name) LIKE CONCAT('%', :searchPattern, '%') ESCAPE '!')
              AND (:availableOnly = false OR (p.available = true AND p.availableQuantity > 0))
            ORDER BY p.createdAt DESC
            """)
    List<Product> searchCatalog(
            @Param("searchPattern") String searchPattern,
            @Param("categoryId") Long categoryId,
            @Param("availableOnly") boolean availableOnly
    );

    @EntityGraph(attributePaths = {"farmer", "category"})
    Optional<Product> findWithDetailsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p JOIN FETCH p.farmer JOIN FETCH p.category WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COUNT(oi) > 0 FROM OrderItem oi WHERE oi.product.id = :productId")
    boolean isReferencedInOrders(@Param("productId") Long productId);

    @Query("SELECT COUNT(ci) > 0 FROM CartItem ci WHERE ci.product.id = :productId")
    boolean isReferencedInCarts(@Param("productId") Long productId);

    @EntityGraph(attributePaths = {"farmer", "category"})
    List<Product> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);

    @EntityGraph(attributePaths = {"farmer", "category"})
    List<Product> findAllByOrderByCreatedAtDesc();

    long countByCategoryId(Long categoryId);
}
