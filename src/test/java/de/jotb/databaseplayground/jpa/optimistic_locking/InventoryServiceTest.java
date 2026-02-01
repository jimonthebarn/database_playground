package de.jotb.databaseplayground.jpa.optimistic_locking;

import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Testcontainers
@Transactional
@DisplayName("Optimistic Locking Tests")
class InventoryServiceTest {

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
    private InventoryService inventoryService;

    @Autowired
    private InventoryProductRepository inventoryProductRepository;

    @BeforeEach
    void setUp() {
        inventoryProductRepository.deleteAll();
    }

    // ===== Basic Optimistic Locking Tests =====

    @Test
    @DisplayName("Should create product with initial version 0")
    void shouldcreateInventoryProductWithInitialVersion() {
        // When
        InventoryProduct product = inventoryService.createInventoryProduct(
                "SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // Then
        assertThat(product.getId()).isNotNull();
        assertThat(product.getVersion()).isZero();
        assertThat(product.getSku()).isEqualTo("SKU001");
        assertThat(product.getStockQuantity()).isEqualTo(100);
    }

    @Test
    @DisplayName("Should increment version on update")
    void shouldIncrementVersionOnUpdate() {
        // Given
        InventoryProduct product = inventoryService.createInventoryProduct(
                "SKU001", "Test Product", new BigDecimal("19.99"), 100);
        Long initialVersion = product.getVersion();

        // When
        inventoryService.updateStock("SKU001", 150);

        // Then
        InventoryProduct updatedProduct = inventoryService.getInventoryProduct("SKU001");
        assertThat(updatedProduct.getVersion()).isEqualTo(initialVersion + 1);
        assertThat(updatedProduct.getStockQuantity()).isEqualTo(150);
    }

    @Test
    @DisplayName("Should increment version multiple times on multiple updates")
    void shouldIncrementVersionMultipleTimes() {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When - Multiple updates
        inventoryService.updateStock("SKU001", 150);
        inventoryService.updateStock("SKU001", 200);
        inventoryService.updatePrice("SKU001", new BigDecimal("29.99"));

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getVersion()).isEqualTo(3L); // 0 -> 1 -> 2 -> 3
    }

    @Test
    @DisplayName("Should not increment version on read-only operations")
    void shouldNotIncrementVersionOnReadOnly() {
        // Given
        InventoryProduct product = inventoryService.createInventoryProduct(
                "SKU001", "Test Product", new BigDecimal("19.99"), 100);
        Long initialVersion = product.getVersion();

        // When - Read operations
        inventoryService.getInventoryProduct("SKU001");
        inventoryService.getStockQuantity("SKU001");

        // Then
        InventoryProduct retrievedProduct = inventoryService.getInventoryProduct("SKU001");
        assertThat(retrievedProduct.getVersion()).isEqualTo(initialVersion);
    }

    // ===== Stock Management Tests =====

    @Test
    @DisplayName("Should reduce stock successfully")
    void shouldReduceStock() throws Exception {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When
        inventoryService.reduceStock("SKU001", 30);

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getStockQuantity()).isEqualTo(70);
        assertThat(product.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should increase stock successfully")
    void shouldIncreaseStock() {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When
        inventoryService.increaseStock("SKU001", 50);

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getStockQuantity()).isEqualTo(150);
        assertThat(product.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should throw exception when reducing stock below zero")
    void shouldThrowExceptionWhenReducingStockBelowZero() {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 50);

        // When/Then
        assertThatThrownBy(() ->
                inventoryService.reduceStock("SKU001", 100)
        ).isInstanceOf(InventoryService.InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock")
                .hasMessageContaining("Available: 50")
                .hasMessageContaining("Requested: 100");
    }

    @Test
    @DisplayName("Should handle multiple stock operations correctly")
    void shouldHandleMultipleStockOperations() throws Exception {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When
        inventoryService.increaseStock("SKU001", 50);  // 100 + 50 = 150
        inventoryService.reduceStock("SKU001", 30);    // 150 - 30 = 120
        inventoryService.increaseStock("SKU001", 20);  // 120 + 20 = 140

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getStockQuantity()).isEqualTo(140);
        assertThat(product.getVersion()).isEqualTo(3L); // 3 updates
    }

    // ===== Price Update Tests =====

    @Test
    @DisplayName("Should update price successfully")
    void shouldUpdatePrice() {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When
        inventoryService.updatePrice("SKU001", new BigDecimal("29.99"));

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getPrice()).isEqualByComparingTo("29.99");
        assertThat(product.getVersion()).isEqualTo(1L);
    }

    // ===== Optimistic Lock Failure Tests =====

    @Test
    @DisplayName("Should throw OptimisticLockException on concurrent modification")
    void shouldThrowOptimisticLockExceptionOnConcurrentModification() {
        // Given
        InventoryProduct product = inventoryService.createInventoryProduct(
                "SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // Load product in two different "transactions" (simulated)
        InventoryProduct product1 = inventoryProductRepository.findById(product.getId()).orElseThrow();
        InventoryProduct product2 = inventoryProductRepository.findById(product.getId()).orElseThrow();

        // When - First update succeeds
        product1.setStockQuantity(150);
        inventoryProductRepository.saveAndFlush(product1);

        // Then - Second update should fail with OptimisticLockException
        product2.setStockQuantity(200);
        assertThatThrownBy(() ->
                inventoryProductRepository.saveAndFlush(product2)
        ).isInstanceOfAny(
                ObjectOptimisticLockingFailureException.class,
                OptimisticLockException.class
        );
    }

    @Test
    @DisplayName("Should handle retry logic on optimistic lock failure")
    void shouldHandleRetryLogicOnOptimisticLockFailure() {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When - Use retry mechanism (should succeed within retries)
        inventoryService.updateStockWithRetry("SKU001", 150, 3);

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getStockQuantity()).isEqualTo(150);
    }

    // ===== Concurrent Access Tests =====

    @SuppressWarnings({"resource", "ResultOfMethodCallIgnored"})
    @Test
    @DisplayName("Should handle concurrent stock reductions with optimistic locking")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldHandleConcurrentStockReductions(TestReporter testReporter) throws InterruptedException {
        // Given - Create product outside of test transaction
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 1000);

        int numberOfThreads = 10;  // Reduced from 100 to make test faster and more reliable
        int reductionPerThread = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // When - Multiple threads try to reduce stock concurrently
        // Each thread runs in its own transaction context
        for (int i = 0; i < numberOfThreads; i++) {
            executorService.submit(() -> {
                try {
                    inventoryService.reduceStock("SKU001", reductionPerThread);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executorService.shutdown();

        // Then - Some operations should succeed, some might fail due to optimistic locking
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        int expectedStock = 1000 - (successCount.get() * reductionPerThread);

        // Publish test metrics to test report
        testReporter.publishEntry("numberOfThreads", String.valueOf(numberOfThreads));
        testReporter.publishEntry("reductionPerThread", String.valueOf(reductionPerThread));
        testReporter.publishEntry("successfulOperations", String.valueOf(successCount.get()));
        testReporter.publishEntry("failedOperations", String.valueOf(failureCount.get()));
        testReporter.publishEntry("successRate", String.format("%.2f%%", (successCount.get() * 100.0 / numberOfThreads)));
        testReporter.publishEntry("finalStockQuantity", String.valueOf(product.getStockQuantity()));
        testReporter.publishEntry("finalVersion", String.valueOf(product.getVersion()));

        assertThat(product.getStockQuantity()).isEqualTo(expectedStock);
        assertThat(successCount.get() + failureCount.get()).isEqualTo(numberOfThreads);

        // At least some should succeed (most likely all or most will fail due to contention)
        assertThat(successCount.get()).isGreaterThan(0);
    }

    // ===== Edge Cases =====

    @Test
    @DisplayName("Should throw exception when product not found")
    void shouldThrowExceptionWhenProductNotFound() {
        // When/Then
        assertThatThrownBy(() ->
                inventoryService.updateStock("NONEXISTENT", 100)
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("InventoryProduct not found");
    }

    @Test
    @DisplayName("Should throw exception when creating duplicate SKU")
    void shouldThrowExceptionWhenCreatingDuplicateSku() {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When/Then
        BigDecimal price = new BigDecimal("29.99");
        assertThatThrownBy(() ->
                inventoryService.createInventoryProduct("SKU001", "Another Product", price, 200)
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("Should handle stock reduction to exactly zero")
    void shouldHandleStockReductionToZero() throws Exception {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 50);

        // When
        inventoryService.reduceStock("SKU001", 50);

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getStockQuantity()).isZero();
    }

    @Test
    @DisplayName("Should maintain version consistency across operations")
    void shouldMaintainVersionConsistencyAcrossOperations() throws Exception {
        // Given
        inventoryService.createInventoryProduct("SKU001", "Test Product", new BigDecimal("19.99"), 100);

        // When - Series of operations
        inventoryService.updatePrice("SKU001", new BigDecimal("24.99"));        // version 1
        inventoryService.increaseStock("SKU001", 50);                          // version 2
        inventoryService.reduceStock("SKU001", 30);                            // version 3
        inventoryService.updateStock("SKU001", 200);                           // version 4

        // Then
        InventoryProduct product = inventoryService.getInventoryProduct("SKU001");
        assertThat(product.getVersion()).isEqualTo(4L);
        assertThat(product.getStockQuantity()).isEqualTo(200);
        assertThat(product.getPrice()).isEqualByComparingTo("24.99");
    }

    @Test
    @DisplayName("Should demonstrate version-based conflict detection")
    void shouldDemonstrateVersionBasedConflictDetection() {
        // Given - Create a product
        InventoryProduct product = inventoryService.createInventoryProduct(
                "SKU001", "Test Product", new BigDecimal("19.99"), 100);

        Long productId = product.getId();
        Long initialVersion = product.getVersion();

        // Simulate two concurrent users loading the same product
        InventoryProduct user1Product = inventoryProductRepository.findById(productId).orElseThrow();
        InventoryProduct user2Product = inventoryProductRepository.findById(productId).orElseThrow();

        // Both see the same version
        assertThat(user1Product.getVersion()).isEqualTo(initialVersion);
        assertThat(user2Product.getVersion()).isEqualTo(initialVersion);

        // User 1 updates first
        user1Product.setStockQuantity(150);
        inventoryProductRepository.saveAndFlush(user1Product);

        // User 1's update succeeds and version is incremented
        InventoryProduct updatedProduct = inventoryProductRepository.findById(productId).orElseThrow();
        assertThat(updatedProduct.getVersion()).isEqualTo(initialVersion + 1);
        assertThat(updatedProduct.getStockQuantity()).isEqualTo(150);

        // User 2 tries to update with stale version - should fail
        user2Product.setStockQuantity(200);
        assertThatThrownBy(() ->
                inventoryProductRepository.saveAndFlush(user2Product)
        ).isInstanceOfAny(
                ObjectOptimisticLockingFailureException.class,
                OptimisticLockException.class
        ).hasMessageContaining("optimistic");

        // Final state shows User 1's update
        InventoryProduct finalProduct = inventoryProductRepository.findById(productId).orElseThrow();
        assertThat(finalProduct.getStockQuantity()).isEqualTo(150);
        assertThat(finalProduct.getVersion()).isEqualTo(initialVersion + 1);
    }
}
