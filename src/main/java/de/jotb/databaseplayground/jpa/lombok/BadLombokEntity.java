package de.jotb.databaseplayground.jpa.lombok;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.HashSet;
import java.util.Set;

/**
 * BAD EXAMPLE: Entity using @Data which causes issues with JPA.
 * Problems:
 * 1. @Data includes @EqualsAndHashCode which can cause infinite loops with bidirectional relationships
 * 2. @Data includes @ToString which can cause lazy loading issues and infinite loops
 * 3. @Data includes setters which might be used to modify collections directly
 */
@Entity
@Table(name = "bad_lombok_parent")
@Data
public class BadLombokEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<BadLombokChild> children = new HashSet<>();
}

