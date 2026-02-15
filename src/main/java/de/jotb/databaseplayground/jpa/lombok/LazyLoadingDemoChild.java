package de.jotb.databaseplayground.jpa.lombok;

import jakarta.persistence.*;
import lombok.Data;

/**
 * Simple child entity without bidirectional relationship.
 * This avoids StackOverflowError and allows us to focus on lazy loading issues.
 */
@Entity
@Table(name = "lazy_demo_child")
@Data
public class LazyLoadingDemoChild {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    // No reference back to parent - unidirectional relationship
}

