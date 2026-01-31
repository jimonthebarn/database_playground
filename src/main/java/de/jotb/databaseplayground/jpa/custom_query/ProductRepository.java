package de.jotb.databaseplayground.jpa.custom_query;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository demonstrating various custom query approaches in Spring Data JPA:
 * - Derived query methods (method name conventions)
 * - @Query with JPQL
 * - @Query with native SQL
 * - Named parameters
 * - Positional parameters
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    // ===== Derived Query Methods (Spring Data JPA method name conventions) =====

    /**
     * Find products by name (exact match)
     */
    List<Product> findByName(String name);

    /**
     * Find products by name containing text (case-insensitive)
     */
    List<Product> findByNameContainingIgnoreCase(String namePart);

    /**
     * Find products by category
     */
    List<Product> findByCategory(String category);

    /**
     * Find active products
     */
    List<Product> findByActiveTrue();

    /**
     * Find products with price between min and max
     */
    List<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);

    /**
     * Find products with price less than specified value
     */
    List<Product> findByPriceLessThan(BigDecimal maxPrice);

    /**
     * Find products by category and active status, ordered by price
     */
    List<Product> findByCategoryAndActiveTrueOrderByPriceAsc(String category);

    /**
     * Find products with stock quantity greater than specified value
     */
    List<Product> findByStockQuantityGreaterThan(Integer quantity);


    // ===== @Query with JPQL =====

    /**
     * Find products by category using JPQL with named parameter
     */
    @Query("SELECT p FROM Product p WHERE p.category = :category")
    List<Product> findProductsByCategory(@Param("category") String category);

    /**
     * Find products by name using JPQL with positional parameter
     */
    @Query("SELECT p FROM Product p WHERE p.name LIKE %?1%")
    List<Product> searchProductsByName(String namePart);

    /**
     * Find products with price in range using JPQL
     */
    @Query("SELECT p FROM Product p WHERE p.price >= :minPrice AND p.price <= :maxPrice")
    List<Product> findProductsInPriceRange(
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice
    );

    /**
     * Find active products by category with custom ordering using JPQL
     */
    @Query("SELECT p FROM Product p WHERE p.category = :category AND p.active = true ORDER BY p.price DESC, p.name ASC")
    List<Product> findActiveProductsByCategoryOrderedByPrice(@Param("category") String category);

    /**
     * Count products by category using JPQL
     */
    @Query("SELECT COUNT(p) FROM Product p WHERE p.category = :category")
    long countProductsByCategory(@Param("category") String category);

    /**
     * Find products created after specific date using JPQL
     */
    @Query("SELECT p FROM Product p WHERE p.createdAt > :date")
    List<Product> findProductsCreatedAfter(@Param("date") LocalDateTime date);

    /**
     * Find products with low stock (custom business logic) using JPQL
     */
    @Query("SELECT p FROM Product p WHERE p.stockQuantity < :threshold AND p.active = true")
    List<Product> findLowStockProducts(@Param("threshold") Integer threshold);


    // ===== @Query with Native SQL =====

    /**
     * Find products by category using native SQL
     */
    @Query(value = "SELECT * FROM product WHERE category = :category", nativeQuery = true)
    List<Product> findProductsByCategoryNative(@Param("category") String category);

    /**
     * Find products with price less than average using native SQL
     */
    @Query(value = "SELECT * FROM product WHERE price < (SELECT AVG(price) FROM product)", nativeQuery = true)
    List<Product> findProductsBelowAveragePrice();

    /**
     * Search products by name or description using native SQL with ILIKE (PostgreSQL specific)
     */
    @Query(value = "SELECT * FROM product WHERE name ILIKE %:searchTerm% OR description ILIKE %:searchTerm%",
           nativeQuery = true)
    List<Product> fullTextSearch(@Param("searchTerm") String searchTerm);

    /**
     * Find top N expensive products using native SQL
     */
    @Query(value = "SELECT * FROM product ORDER BY price DESC LIMIT :limit", nativeQuery = true)
    List<Product> findTopExpensiveProducts(@Param("limit") int limit);


    // ===== Custom Queries with Projections =====

    /**
     * Get distinct categories using JPQL
     */
    @Query("SELECT DISTINCT p.category FROM Product p ORDER BY p.category")
    List<String> findAllCategories();

    /**
     * Calculate total value of inventory by category using JPQL
     */
    @Query("SELECT p.category, SUM(p.price * p.stockQuantity) FROM Product p GROUP BY p.category")
    List<Object[]> calculateInventoryValueByCategory();

    /**
     * Find product name and price only using JPQL (DTO projection)
     */
    @Query("SELECT p.name, p.price FROM Product p WHERE p.active = true ORDER BY p.price DESC")
    List<Object[]> findProductNameAndPrice();


    // ===== Complex Queries =====

    /**
     * Find products matching multiple criteria using JPQL
     */
    @Query("""
            SELECT p FROM Product p 
            WHERE (:category IS NULL OR p.category = :category)
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
              AND (:active IS NULL OR p.active = :active)
            ORDER BY p.name
            """)
    List<Product> searchProducts(
            @Param("category") String category,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("active") Boolean active
    );

    /**
     * Find single product by name (case-insensitive) using JPQL
     */
    @Query("SELECT p FROM Product p WHERE LOWER(p.name) = LOWER(:name)")
    Optional<Product> findByNameIgnoreCase(@Param("name") String name);
}
