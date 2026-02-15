package de.jotb.databaseplayground.jpa.lombok;

import jakarta.persistence.*;
import lombok.Data;

/**
 * BAD EXAMPLE: Child entity using @Data with bidirectional relationship.
 * This causes infinite loops in equals(), hashCode(), and toString().
 */
@Entity
@Table(name = "bad_lombok_child")
@Data
public class BadLombokChild {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private BadLombokEntity parent;
}

