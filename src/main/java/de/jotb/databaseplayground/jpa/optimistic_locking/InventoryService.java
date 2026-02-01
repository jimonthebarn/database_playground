package de.jotb.databaseplayground.jpa.optimistic_locking;

import jakarta.persistence.OptimisticLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Service demonstrating optimistic locking scenarios.
 *
 * Optimistic locking assumes conflicts are rare and only checks
 * for conflicts when committing the transaction.
 *
 * Key benefits:
 * - Better performance (no database locks)
 * - Better scalability
 * - Suitable for scenarios with low contention
 *
 * How it works:
 * 1. Entity is loaded with current version
 * 2. Business logic modifies the entity
 * 3. On save, JPA checks if version in DB matches loaded version
 * 4. If versions match: update succeeds, version incremented
 * 5. If versions don't match: OptimisticLockException thrown
 */
@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryProductRepository inventoryInventoryProductRepository;

    public InventoryService(InventoryProductRepository inventoryInventoryProductRepository) {
        this.inventoryInventoryProductRepository = inventoryInventoryProductRepository;
    }

    /**
     * Creates a new product in the inventory.
     * Version starts at 0 (or null, depending on JPA provider).
     */
    @Transactional
    public InventoryProduct createInventoryProduct(String sku, String name, BigDecimal price, Integer initialStock) {
        log.info("Creating product: {}", sku);

        if (inventoryInventoryProductRepository.findBySku(sku).isPresent()) {
            throw new IllegalArgumentException("InventoryProduct with SKU already exists: " + sku);
        }

        InventoryProduct product = new InventoryProduct(sku, name, price, initialStock);
        return inventoryInventoryProductRepository.save(product);
    }

    /**
     * Example 1: Simple optimistic locking - update stock quantity.
     * If another transaction modifies the product before this one commits,
     * OptimisticLockException will be thrown.
     */
    @Transactional
    public void updateStock(String sku, Integer newQuantity) {
        log.info("Updating stock for SKU {} to {}", sku, newQuantity);

        InventoryProduct product = inventoryInventoryProductRepository.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("InventoryProduct not found: " + sku));

        log.info("Current version: {}, Current stock: {}", product.getVersion(), product.getStockQuantity());

        product.setStockQuantity(newQuantity);
        inventoryInventoryProductRepository.save(product);

        log.info("Stock updated. New version: {}", product.getVersion());
    }

    /**
     * Example 2: Reduce stock (e.g., for order fulfillment).
     * Demonstrates optimistic locking in a real-world scenario.
     */
    @Transactional
    public void reduceStock(String sku, Integer quantity) throws InsufficientStockException {
        log.info("Reducing stock for SKU {} by {}", sku, quantity);

        InventoryProduct product = inventoryInventoryProductRepository.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("InventoryProduct not found: " + sku));

        if (product.getStockQuantity() < quantity) {
            throw new InsufficientStockException(
                    String.format("Insufficient stock for SKU %s. Available: %d, Requested: %d",
                            sku, product.getStockQuantity(), quantity));
        }

        product.setStockQuantity(product.getStockQuantity() - quantity);
        inventoryInventoryProductRepository.save(product);

        log.info("Stock reduced. New quantity: {}, Version: {}",
                product.getStockQuantity(), product.getVersion());
    }

    /**
     * Example 3: Increase stock (e.g., for restocking).
     */
    @Transactional
    public void increaseStock(String sku, Integer quantity) {
        log.info("Increasing stock for SKU {} by {}", sku, quantity);

        InventoryProduct product = inventoryInventoryProductRepository.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("InventoryProduct not found: " + sku));

        product.setStockQuantity(product.getStockQuantity() + quantity);
        inventoryInventoryProductRepository.save(product);

        log.info("Stock increased. New quantity: {}, Version: {}",
                product.getStockQuantity(), product.getVersion());
    }

    /**
     * Example 4: Update price with optimistic locking.
     */
    @Transactional
    public void updatePrice(String sku, BigDecimal newPrice) {
        log.info("Updating price for SKU {} to {}", sku, newPrice);

        InventoryProduct product = inventoryInventoryProductRepository.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("InventoryProduct not found: " + sku));

        product.setPrice(newPrice);
        inventoryInventoryProductRepository.save(product);

        log.info("Price updated. Version: {}", product.getVersion());
    }

    /**
     * Example 5: Handling optimistic lock failures with retry logic.
     * This is a common pattern when dealing with concurrent updates.
     */
    @Transactional
    public void updateStockWithRetry(String sku, Integer newQuantity, int maxRetries) {
        int attempt = 0;

        while (attempt < maxRetries) {
            try {
                log.info("Attempt {} to update stock for SKU {}", attempt + 1, sku);
                updateStock(sku, newQuantity);
                return; // Success
            } catch (ObjectOptimisticLockingFailureException | OptimisticLockException e) {
                attempt++;
                log.warn("Optimistic lock failure on attempt {}. Retrying...", attempt);

                if (attempt >= maxRetries) {
                    log.error("Max retry attempts reached for SKU: {}", sku);
                    throw new RuntimeException("Failed to update stock after " + maxRetries + " attempts", e);
                }

                // Small delay before retry (optional)
                try {
                    Thread.sleep(50 * attempt); // Exponential backoff
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted during retry", ie);
                }
            }
        }
    }

    /**
     * Example 6: Read-only access doesn't increment version.
     */
    @Transactional(readOnly = true)
    public InventoryProduct getInventoryProduct(String sku) {
        log.info("Getting product: {}", sku);
        return inventoryInventoryProductRepository.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("InventoryProduct not found: " + sku));
    }

    /**
     * Example 7: Get current stock quantity.
     */
    @Transactional(readOnly = true)
    public Integer getStockQuantity(String sku) {
        InventoryProduct product = inventoryInventoryProductRepository.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("InventoryProduct not found: " + sku));
        return product.getStockQuantity();
    }

    /**
     * Custom exception for insufficient stock scenarios.
     */
    public static class InsufficientStockException extends Exception {
        public InsufficientStockException(String message) {
            super(message);
        }
    }
}
