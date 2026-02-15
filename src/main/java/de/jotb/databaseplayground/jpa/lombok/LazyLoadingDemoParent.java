package de.jotb.databaseplayground.jpa.lombok;

import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Entity demonstrating lazy loading issues with @Data's toString().
 * This entity uses @Data which includes toString() that accesses lazy collections.
 *
 * Note: We avoid bidirectional relationships here to isolate the lazy loading problem
 * from the StackOverflowError problem.
 */
@Entity
@Table(name = "lazy_demo_parent")
@Data
public class LazyLoadingDemoParent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    /**
     * LAZY collection - accessing this outside of a transaction will cause LazyInitializationException
     * when toString() is called (because @Data includes collections in toString)
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "parent_id")
    private List<LazyLoadingDemoChild> children = new ArrayList<>();
}

