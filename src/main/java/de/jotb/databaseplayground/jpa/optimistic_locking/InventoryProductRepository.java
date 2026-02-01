package de.jotb.databaseplayground.jpa.optimistic_locking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface InventoryProductRepository extends JpaRepository<InventoryProduct, Long> {

    Optional<InventoryProduct> findBySku(String sku);

    @Query("SELECT p FROM InventoryProduct p WHERE p.sku = :sku")
    Optional<InventoryProduct> findBySkuWithJpql(String sku);
}
