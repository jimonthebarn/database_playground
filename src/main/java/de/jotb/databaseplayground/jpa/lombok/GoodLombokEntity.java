package de.jotb.databaseplayground.jpa.lombok;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

/**
 * GOOD EXAMPLE: Entity using Lombok annotations carefully.
 * Best practices:
 * 1. Use @Getter/@Setter instead of @Data
 * 2. Exclude lazy-loaded fields from toString to avoid lazy loading issues
 * 3. Only use ID for equals/hashCode (business key pattern)
 * 4. Exclude bidirectional relationships from toString and equals/hashCode
 * 5. Use List instead of Set to avoid issues with ID-based equals/hashCode for unpersisted entities
 */
@Entity
@Table(name = "good_lombok_parent")
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class GoodLombokEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    @ToString.Include
    private String name;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
    // Excluded from toString and equals/hashCode to avoid issues
    // Using List instead of Set to avoid problems with ID-based equals/hashCode
    private List<GoodLombokChild> children = new ArrayList<>();

    /**
     * Helper method to manage bidirectional relationship.
     */
    public void addChild(GoodLombokChild child) {
        children.add(child);
        child.setParent(this);
    }

    /**
     * Helper method to manage bidirectional relationship.
     */
    public void removeChild(GoodLombokChild child) {
        children.remove(child);
        child.setParent(null);
    }
}

