package de.jotb.databaseplayground.jpa.lombok;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * GOOD EXAMPLE: Child entity using Lombok annotations carefully.
 * Best practices:
 * 1. Exclude parent from toString to avoid infinite recursion
 * 2. Use only ID for equals/hashCode
 */
@Entity
@Table(name = "good_lombok_child")
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class GoodLombokChild {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    @ToString.Include
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    // Excluded from toString and equals/hashCode to avoid issues
    private GoodLombokEntity parent;
}

