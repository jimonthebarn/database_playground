package de.jotb.databaseplayground.jpa.custom_query;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("ProductRepository Custom Query Tests")
class ProductRepositoryTest {

    @SuppressWarnings("resource")
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.liquibase.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @Autowired
    private ProductRepository productRepository;

    private Product laptop;
    private Product smartphone;
    private Product tablet;
    private Product monitor;
    private Product keyboard;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();

        laptop = new Product("Gaming Laptop", "High-performance gaming laptop with RTX 4080",
                new BigDecimal("1999.99"), 10, "Electronics");
        smartphone = new Product("Smartphone Pro", "Latest flagship smartphone",
                new BigDecimal("899.99"), 50, "Electronics");
        tablet = new Product("Tablet Air", "Lightweight tablet for productivity",
                new BigDecimal("599.99"), 30, "Electronics");
        monitor = new Product("4K Monitor", "27-inch 4K display",
                new BigDecimal("399.99"), 15, "Electronics");
        keyboard = new Product("Mechanical Keyboard", "RGB mechanical keyboard",
                new BigDecimal("129.99"), 0, "Accessories");

        keyboard.setActive(false); // Make keyboard inactive

        productRepository.saveAll(List.of(laptop, smartphone, tablet, monitor, keyboard));
    }

    // ===== Derived Query Method Tests =====

    @Test
    @DisplayName("Should find product by exact name")
    void shouldFindByName() {
        // When
        List<Product> products = productRepository.findByName("Gaming Laptop");

        // Then
        assertThat(products)
                .hasSize(1)
                .first()
                .satisfies(product -> {
                    assertThat(product.getName()).isEqualTo("Gaming Laptop");
                    assertThat(product.getPrice()).isEqualByComparingTo("1999.99");
                });
    }

    @Test
    @DisplayName("Should find products by name containing text (case-insensitive)")
    void shouldFindByNameContainingIgnoreCase() {
        // When
        List<Product> products = productRepository.findByNameContainingIgnoreCase("laptop");

        // Then
        assertThat(products)
                .hasSize(1)
                .extracting(Product::getName)
                .containsExactly("Gaming Laptop");
    }

    @Test
    @DisplayName("Should find products by category")
    void shouldFindByCategory() {
        // When
        List<Product> products = productRepository.findByCategory("Electronics");

        // Then
        assertThat(products)
                .hasSize(4)
                .extracting(Product::getCategory)
                .containsOnly("Electronics");
    }

    @Test
    @DisplayName("Should find only active products")
    void shouldFindActiveProducts() {
        // When
        List<Product> products = productRepository.findByActiveTrue();

        // Then
        assertThat(products)
                .hasSize(4)
                .allSatisfy(product -> assertThat(product.getActive()).isTrue());
    }

    @Test
    @DisplayName("Should find products with price between min and max")
    void shouldFindByPriceBetween() {
        // When
        List<Product> products = productRepository.findByPriceBetween(
                new BigDecimal("400"), new BigDecimal("1000"));

        // Then
        assertThat(products)
                .hasSize(2)
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Smartphone Pro", "Tablet Air");
    }

    @Test
    @DisplayName("Should find products with price less than specified value")
    void shouldFindByPriceLessThan() {
        // When
        List<Product> products = productRepository.findByPriceLessThan(new BigDecimal("500"));

        // Then
        assertThat(products)
                .hasSize(2)
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("4K Monitor", "Mechanical Keyboard");
    }

    @Test
    @DisplayName("Should find active products by category ordered by price")
    void shouldFindByCategoryAndActiveTrueOrderedByPrice() {
        // When
        List<Product> products = productRepository.findByCategoryAndActiveTrueOrderByPriceAsc("Electronics");

        // Then
        assertThat(products)
                .hasSize(4)
                .extracting(Product::getName)
                .containsExactly("4K Monitor", "Tablet Air", "Smartphone Pro", "Gaming Laptop");
    }

    @Test
    @DisplayName("Should find products with stock greater than threshold")
    void shouldFindByStockQuantityGreaterThan() {
        // When
        List<Product> products = productRepository.findByStockQuantityGreaterThan(20);

        // Then
        assertThat(products)
                .hasSize(2)
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Smartphone Pro", "Tablet Air");
    }

    // ===== @Query with JPQL Tests =====

    @Test
    @DisplayName("Should find products by category using JPQL with named parameter")
    void shouldFindProductsByCategoryJPQL() {
        // When
        List<Product> products = productRepository.findProductsByCategory("Accessories");

        // Then
        assertThat(products)
                .hasSize(1)
                .first()
                .satisfies(product -> assertThat(product.getName()).isEqualTo("Mechanical Keyboard"));
    }

    @Test
    @DisplayName("Should search products by name using JPQL with positional parameter")
    void shouldSearchProductsByName() {
        // When
        List<Product> products = productRepository.searchProductsByName("Pro");

        // Then
        assertThat(products)
                .hasSize(1)
                .extracting(Product::getName)
                .containsExactly("Smartphone Pro");
    }

    @Test
    @DisplayName("Should find products in price range using JPQL")
    void shouldFindProductsInPriceRange() {
        // When
        List<Product> products = productRepository.findProductsInPriceRange(
                new BigDecimal("500"), new BigDecimal("1000"));

        // Then
        assertThat(products)
                .hasSize(2)
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Smartphone Pro", "Tablet Air");
    }

    @Test
    @DisplayName("Should find active products by category ordered by price using JPQL")
    void shouldFindActiveProductsByCategoryOrderedByPrice() {
        // When
        List<Product> products = productRepository.findActiveProductsByCategoryOrderedByPrice("Electronics");

        // Then
        assertThat(products)
                .hasSize(4)
                .extracting(Product::getName)
                .containsExactly("Gaming Laptop", "Smartphone Pro", "Tablet Air", "4K Monitor");
    }

    @Test
    @DisplayName("Should count products by category using JPQL")
    void shouldCountProductsByCategory() {
        // When
        long count = productRepository.countProductsByCategory("Electronics");

        // Then
        assertThat(count).isEqualTo(4);
    }

    @Test
    @DisplayName("Should find products created after specific date using JPQL")
    void shouldFindProductsCreatedAfter() {
        // Given
        LocalDateTime oneDayAgo = LocalDateTime.now().minusDays(1);

        // When
        List<Product> products = productRepository.findProductsCreatedAfter(oneDayAgo);

        // Then
        assertThat(products)
                .hasSize(5)
                .allSatisfy(product -> assertThat(product.getCreatedAt()).isAfter(oneDayAgo));
    }

    @Test
    @DisplayName("Should find low stock products using JPQL")
    void shouldFindLowStockProducts() {
        // When
        List<Product> products = productRepository.findLowStockProducts(20);

        // Then
        assertThat(products)
                .hasSize(2)
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Gaming Laptop", "4K Monitor");
    }

    // ===== @Query with Native SQL Tests =====

    @Test
    @DisplayName("Should find products by category using native SQL")
    void shouldFindProductsByCategoryNative() {
        // When
        List<Product> products = productRepository.findProductsByCategoryNative("Electronics");

        // Then
        assertThat(products)
                .hasSize(4)
                .allSatisfy(product -> assertThat(product.getCategory()).isEqualTo("Electronics"));
    }

    @Test
    @DisplayName("Should find products below average price using native SQL")
    void shouldFindProductsBelowAveragePrice() {
        // When
        List<Product> products = productRepository.findProductsBelowAveragePrice();

        // Then
        assertThat(products)
                .isNotEmpty()
                .allSatisfy(product -> assertThat(product.getPrice()).isLessThan(new BigDecimal("800")));
    }

    @Test
    @DisplayName("Should perform full text search using native SQL")
    void shouldFullTextSearch() {
        // When
        List<Product> products = productRepository.fullTextSearch("gaming");

        // Then
        assertThat(products)
                .hasSize(1)
                .first()
                .satisfies(product -> {
                    assertThat(product.getName()).containsIgnoringCase("gaming");
                });
    }

    @Test
    @DisplayName("Should find top N expensive products using native SQL")
    void shouldFindTopExpensiveProducts() {
        // When
        List<Product> products = productRepository.findTopExpensiveProducts(3);

        // Then
        assertThat(products)
                .hasSize(3)
                .extracting(Product::getName)
                .containsExactly("Gaming Laptop", "Smartphone Pro", "Tablet Air");
    }

    // ===== Custom Queries with Projections Tests =====

    @Test
    @DisplayName("Should get distinct categories")
    void shouldFindAllCategories() {
        // When
        List<String> categories = productRepository.findAllCategories();

        // Then
        assertThat(categories)
                .hasSize(2)
                .containsExactlyInAnyOrder("Accessories", "Electronics");
    }

    @Test
    @DisplayName("Should calculate inventory value by category")
    void shouldCalculateInventoryValueByCategory() {
        // When
        List<Object[]> results = productRepository.calculateInventoryValueByCategory();

        // Then
        assertThat(results).isNotEmpty();

        // Find Electronics category result
        Optional<Object[]> electronicsResult = results.stream()
                .filter(row -> "Electronics".equals(row[0]))
                .findFirst();

        assertThat(electronicsResult).isPresent();
    }

    @Test
    @DisplayName("Should find product name and price only")
    void shouldFindProductNameAndPrice() {
        // When
        List<Object[]> results = productRepository.findProductNameAndPrice();

        // Then
        assertThat(results)
                .hasSize(4)
                .allSatisfy(row -> {
                    assertThat(row[0]).isInstanceOf(String.class); // name
                    assertThat(row[1]).isInstanceOf(BigDecimal.class); // price
                });
    }

    // ===== Complex Queries Tests =====

    @Test
    @DisplayName("Should search products with multiple criteria")
    void shouldSearchProductsWithMultipleCriteria() {
        // When - search with category only
        List<Product> electronicsProducts = productRepository.searchProducts(
                "Electronics", null, null, null);

        // Then
        assertThat(electronicsProducts)
                .hasSize(4)
                .allSatisfy(product -> assertThat(product.getCategory()).isEqualTo("Electronics"));

        // When - search with price range
        List<Product> priceRangeProducts = productRepository.searchProducts(
                null, new BigDecimal("500"), new BigDecimal("1000"), null);

        // Then
        assertThat(priceRangeProducts).hasSize(2);

        // When - search with active status
        List<Product> activeProducts = productRepository.searchProducts(
                null, null, null, true);

        // Then
        assertThat(activeProducts).hasSize(4);

        // When - search with all criteria
        List<Product> combinedProducts = productRepository.searchProducts(
                "Electronics", new BigDecimal("100"), new BigDecimal("500"), true);

        // Then
        assertThat(combinedProducts)
                .hasSize(1)
                .first()
                .satisfies(product -> assertThat(product.getName()).isEqualTo("4K Monitor"));
    }

    @Test
    @DisplayName("Should find product by name ignoring case")
    void shouldFindByNameIgnoreCase() {
        // When
        Optional<Product> product = productRepository.findByNameIgnoreCase("GAMING LAPTOP");

        // Then
        assertThat(product)
                .isPresent()
                .hasValueSatisfying(p -> {
                    assertThat(p.getName()).isEqualTo("Gaming Laptop");
                    assertThat(p.getPrice()).isEqualByComparingTo("1999.99");
                });
    }

    @Test
    @DisplayName("Should return empty when product not found by name")
    void shouldReturnEmptyWhenProductNotFoundByName() {
        // When
        Optional<Product> product = productRepository.findByNameIgnoreCase("Non-existent Product");

        // Then
        assertThat(product).isEmpty();
    }
}
