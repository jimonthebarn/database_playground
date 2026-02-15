package de.jotb.databaseplayground.jpa.lombok;

import de.jotb.databaseplayground.jpa.DatabaseContainer;
import jakarta.persistence.EntityManager;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test demonstrating common Lombok pitfalls with JPA entities.
 *
 * <h2>Common Issues:</h2>
 * <ul>
 *   <li><b>@Data with bidirectional relationships:</b> Causes StackOverflowError in toString(), equals(), and hashCode()</li>
 *   <li><b>@ToString including lazy collections:</b> Triggers unnecessary lazy loading</li>
 *   <li><b>@EqualsAndHashCode including mutable fields:</b> Breaks Set/Map contracts when entities are persisted</li>
 *   <li><b>No explicit @NoArgsConstructor:</b> Can cause issues with JPA proxy creation</li>
 * </ul>
 *
 * <h2>Best Practices:</h2>
 * <ul>
 *   <li>Use @Getter/@Setter instead of @Data</li>
 *   <li>Use @EqualsAndHashCode(onlyExplicitlyIncluded = true) and only include the ID</li>
 *   <li>Use @ToString(onlyExplicitlyIncluded = true) and exclude relationships</li>
 *   <li>Add helper methods for bidirectional relationship management</li>
 * </ul>
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Lombok with JPA Entities - Common Pitfalls and Best Practices")
class LombokJpaIssuesTest implements DatabaseContainer {

    private static final Logger log = LoggerFactory.getLogger(LombokJpaIssuesTest.class);

    @Autowired
    private BadLombokEntityRepository badRepository;

    @Autowired
    private GoodLombokEntityRepository goodRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private LazyLoadingDemoParentRepository lazyDemoRepository;

    @BeforeEach
    void setUp() {
        badRepository.deleteAll();
        goodRepository.deleteAll();
        lazyDemoRepository.deleteAll();
    }

    @Test
    @DisplayName("BAD: @Data causes StackOverflowError with bidirectional relationships")
    void shouldDemonstrateToStringStackOverflow() {
        // Given: Parent-child relationship with @Data on both sides
        BadLombokEntity parent = new BadLombokEntity();
        parent.setName("Parent");

        BadLombokChild child = new BadLombokChild();
        child.setName("Child");
        child.setParent(parent);
        parent.getChildren().add(child);

        // When/Then: Saving the entity causes StackOverflowError
        // The error occurs because @Data generates equals/hashCode that includes all fields,
        // leading to circular reference: parent.hashCode() -> children.hashCode() -> child.hashCode() -> parent.hashCode()
        log.info("Attempting to save entity with @Data and bidirectional relationship...");
        assertThatThrownBy(() -> badRepository.save(parent))
                .isInstanceOf(RuntimeException.class)
                .hasCauseInstanceOf(StackOverflowError.class);

        log.info("✓ Demonstrated: @Data's equals/hashCode causes StackOverflowError with bidirectional relationships");
    }

    @Test
    @DisplayName("BAD: @Data includes collections in equals/hashCode causing issues")
    void shouldDemonstrateEqualsHashCodeIssues() {
        // Given: Two parent entities with same name
        BadLombokEntity parent1 = new BadLombokEntity();
        parent1.setName("Same Name");

        BadLombokEntity parent2 = new BadLombokEntity();
        parent2.setName("Same Name");

        // When: Before persistence, they have different hashCodes (no ID yet)
        int hashBefore1 = parent1.hashCode();
        int hashBefore2 = parent2.hashCode();

        log.info("Parent1 hashCode before save: {}", hashBefore1);
        log.info("Parent2 hashCode before save: {}", hashBefore2);

        // Save entities
        parent1 = badRepository.save(parent1);
        parent2 = badRepository.save(parent2);

        // Then: After persistence, hashCode changes (ID is now set)
        int hashAfter1 = parent1.hashCode();
        int hashAfter2 = parent2.hashCode();

        log.info("Parent1 hashCode after save: {}", hashAfter1);
        log.info("Parent2 hashCode after save: {}", hashAfter2);

        // This demonstrates the problem: hashCode changed after persistence
        // If this entity was in a HashSet before save, it would be "lost" after save
        assertThat(hashBefore1).isNotEqualTo(hashAfter1);
        assertThat(hashBefore2).isNotEqualTo(hashAfter2);

        log.info("✓ Demonstrated: @Data's equals/hashCode changes after persistence, breaking Set/Map contracts");
    }

    @Test
    @DisplayName("BAD: Entity gets 'lost' in HashSet after persistence due to changing hashCode")
    void shouldDemonstrateEntityLostInHashSet() {
        // Given: Entity with @Data (hashCode includes all fields including ID)
        BadLombokEntity entity = new BadLombokEntity();
        entity.setName("Important Entity");

        // When: Adding unpersisted entity to HashSet
        java.util.Set<BadLombokEntity> entitySet = new java.util.HashSet<>();
        entitySet.add(entity);

        int hashCodeBeforeSave = entity.hashCode();
        log.info("Entity added to HashSet with hashCode: {}", hashCodeBeforeSave);
        log.info("HashSet size: {}", entitySet.size());
        log.info("HashSet contains entity (before save): {}", entitySet.contains(entity));

        // Then: Entity is in the set
        assertThat(entitySet).hasSize(1);
        assertThat(entitySet.contains(entity)).isTrue();

        // When: Persisting the entity (ID gets assigned, hashCode changes!)
        entity = badRepository.save(entity);
        int hashCodeAfterSave = entity.hashCode();

        log.info("Entity persisted with ID: {}, new hashCode: {}", entity.getId(), hashCodeAfterSave);
        log.info("HashCode changed from {} to {}", hashCodeBeforeSave, hashCodeAfterSave);

        // Then: ❌ PROBLEM: Entity is now "lost" in the HashSet!
        // The HashSet looks in the wrong bucket (based on new hashCode)
        log.info("HashSet contains entity (after save): {}", entitySet.contains(entity));
        assertThat(entitySet.contains(entity)).isFalse();  // Can't find it anymore!

        // But the set still has size 1!
        assertThat(entitySet).hasSize(1);

        // We can even add the "same" entity again (because contains() returns false)
        entitySet.add(entity);
        log.info("Added entity again. HashSet size: {}", entitySet.size());
        assertThat(entitySet).hasSize(2);  // Now we have the SAME object TWICE!

        // Both references in the set point to the exact same object!
        java.util.Iterator<BadLombokEntity> iterator = entitySet.iterator();
        BadLombokEntity first = iterator.next();
        BadLombokEntity second = iterator.next();
        assertThat(first).isSameAs(second);  // Same object instance!

        log.info("✓ Demonstrated: Entity with changing hashCode gets 'lost' in HashSet");
        log.info("  - HashSet can't find the entity after persistence");
        log.info("  - Same object can be added multiple times");
        log.info("  - This violates the Set contract and causes serious bugs!");
    }

    @Test
    @DisplayName("BAD: equals() also changes after persistence, breaking entity comparisons")
    void shouldDemonstrateEqualsChangesAfterPersistence() {
        // Given: Two entities with exactly the same data (but no ID yet)
        BadLombokEntity entity1 = new BadLombokEntity();
        entity1.setName("John Doe");

        BadLombokEntity entity2 = new BadLombokEntity();
        entity2.setName("John Doe");

        // When: Comparing before persistence
        boolean equalsBefore = entity1.equals(entity2);
        log.info("Before persistence:");
        log.info("  entity1: id={}, name={}", entity1.getId(), entity1.getName());
        log.info("  entity2: id={}, name={}", entity2.getId(), entity2.getName());
        log.info("  entity1.equals(entity2) = {}", equalsBefore);

        // Then: They are equal (both have id=null and same name)
        assertThat(entity1).isEqualTo(entity2);
        assertThat(equalsBefore).isTrue();

        // When: Persisting both entities (they get different IDs)
        entity1 = badRepository.save(entity1);
        entity2 = badRepository.save(entity2);

        boolean equalsAfter = entity1.equals(entity2);
        log.info("After persistence:");
        log.info("  entity1: id={}, name={}", entity1.getId(), entity1.getName());
        log.info("  entity2: id={}, name={}", entity2.getId(), entity2.getName());
        log.info("  entity1.equals(entity2) = {}", equalsAfter);

        // Then: ❌ Now they are NOT equal anymore (different IDs)
        // Even though they represent the same logical data!
        assertThat(entity1).isNotEqualTo(entity2);
        assertThat(equalsAfter).isFalse();

        log.info("✓ Demonstrated: equals() changes after persistence");
        log.info("  - Before: same data, both id=null → equals() returns true");
        log.info("  - After: same data, different IDs → equals() returns false");
        log.info("  - Problem: Entities that were 'equal' before are now 'different'!");
        log.info("  - This breaks business logic that relies on entity equality");
    }

    @Test
    @DisplayName("BAD: Same object is not equal to itself after persistence in collections")
    void shouldDemonstrateSameObjectNotEqualToItself() {
        // Given: Entity with @Data
        BadLombokEntity entity = new BadLombokEntity();
        entity.setName("Test Entity");

        // When: Creating a "snapshot" of the entity for comparison
        BadLombokEntity snapshot = new BadLombokEntity();
        snapshot.setName("Test Entity");
        // Both have id=null, so they are equal
        assertThat(entity).isEqualTo(snapshot);
        log.info("Before save: entity.equals(snapshot) = true");

        // When: Persisting entity (gets ID)
        entity = badRepository.save(entity);
        log.info("Entity persisted with ID: {}", entity.getId());

        // Then: ❌ Entity is no longer equal to its "snapshot"
        assertThat(entity).isNotEqualTo(snapshot);
        log.info("After save: entity.equals(snapshot) = false");
        log.info("  entity has id={}, snapshot has id=null", entity.getId());

        // This is problematic in real-world scenarios:
        // - Cache keys become invalid
        // - Business logic comparisons break
        // - DTOs don't match entities anymore
        log.info("✓ Demonstrated: Entity equality changes after persistence");
        log.info("  - Makes it impossible to compare persisted vs unpersisted entities");
        log.info("  - Breaks cache mechanisms and business logic");
    }

    @Test
    @DisplayName("GOOD: Proper Lombok usage avoids StackOverflowError")
    void shouldDemonstrateProperLombokUsage() {
        // Given: Parent-child relationship with proper Lombok annotations
        GoodLombokEntity parent = new GoodLombokEntity();
        parent.setName("Parent");

        GoodLombokChild child = new GoodLombokChild();
        child.setName("Child");

        // Using helper method to manage bidirectional relationship
        parent.addChild(child);

        // When: Saving and calling toString()
        GoodLombokEntity saved = goodRepository.save(parent);

        // Then: toString() works without StackOverflowError
        String parentString = saved.toString();
        String childString = saved.getChildren().get(0).toString();

        log.info("Parent toString: {}", parentString);
        log.info("Child toString: {}", childString);

        assertThat(parentString).contains("Parent");
        assertThat(parentString).doesNotContain("children"); // Excluded from toString
        assertThat(childString).contains("Child");
        assertThat(childString).doesNotContain("parent"); // Excluded from toString

        log.info("✓ Demonstrated: Proper Lombok configuration avoids circular reference issues");
    }

    @Test
    @DisplayName("GOOD: ID-only equals/hashCode provides stable behavior")
    void shouldDemonstrateStableEqualsHashCode() {
        // Given: Entity with ID-only equals/hashCode
        GoodLombokEntity parent1 = new GoodLombokEntity();
        parent1.setName("Name 1");

        GoodLombokEntity parent2 = new GoodLombokEntity();
        parent2.setName("Name 2");

        // When: Before save - both have null IDs
        log.info("Before save - parent1.equals(parent2): {}", parent1.equals(parent2));
        log.info("Before save - parent1.hashCode(): {}", parent1.hashCode());
        log.info("Before save - parent2.hashCode(): {}", parent2.hashCode());

        // Save
        parent1 = goodRepository.save(parent1);
        parent2 = goodRepository.save(parent2);

        int hashAfter1 = parent1.hashCode();
        int hashAfter2 = parent2.hashCode();

        log.info("After save - parent1.hashCode(): {}", hashAfter1);
        log.info("After save - parent2.hashCode(): {}", hashAfter2);
        log.info("After save - parent1.equals(parent2): {}", parent1.equals(parent2));

        // Then: Each entity has its own stable hashCode based on ID
        assertThat(parent1).isNotEqualTo(parent2);
        assertThat(hashAfter1).isNotEqualTo(hashAfter2);

        // The key difference: hashCode is stable after first persistence
        // because it's based only on ID
        GoodLombokEntity reloaded = goodRepository.findById(parent1.getId()).orElseThrow();
        assertThat(reloaded.hashCode()).isEqualTo(hashAfter1);

        log.info("✓ Demonstrated: ID-only equals/hashCode provides stable behavior after persistence");
    }

    @Test
    @DisplayName("GOOD: Helper methods maintain bidirectional relationship consistency")
    void shouldDemonstrateHelperMethods() {
        // Given: Parent with two children
        GoodLombokEntity parent = new GoodLombokEntity();
        parent.setName("Parent");

        GoodLombokChild child1 = new GoodLombokChild();
        child1.setName("Child 1");

        GoodLombokChild child2 = new GoodLombokChild();
        child2.setName("Child 2");

        // When: Using helper methods to manage relationships
        parent.addChild(child1);
        parent.addChild(child2);

        // Then: Both sides of relationship are consistent
        assertThat(parent.getChildren()).hasSize(2);
        assertThat(child1.getParent()).isEqualTo(parent);
        assertThat(child2.getParent()).isEqualTo(parent);

        // When: Saving (cascades to children)
        parent = goodRepository.save(parent);

        // Then: Both children are persisted
        assertThat(parent.getChildren()).hasSize(2);
        assertThat(child1.getId()).isNotNull();
        assertThat(child2.getId()).isNotNull();

        // When: Removing first child
        parent.removeChild(child1);
        parent = goodRepository.save(parent);

        // Then: Only child2 remains
        assertThat(parent.getChildren()).hasSize(1);
        assertThat(child1.getParent()).isNull();
        assertThat(parent.getChildren().get(0).getName()).isEqualTo("Child 2");

        log.info("✓ Demonstrated: Helper methods properly maintain bidirectional relationships");
    }

    @Test
    @DisplayName("BAD: @Data setters can break encapsulation and cause issues")
    void shouldDemonstrateSetterIssues() {
        // Given: Entity with @Data (provides setters for everything)
        BadLombokEntity parent = new BadLombokEntity();
        parent.setName("Parent");

        BadLombokChild child = new BadLombokChild();
        child.setName("Child");

        // When: Direct manipulation of collection (BAD practice)
        parent.getChildren().add(child);
        // Problem: parent side is set, but child.parent is null!

        // Then: Relationship is inconsistent
        assertThat(parent.getChildren()).hasSize(1);
        assertThat(child.getParent()).isNull(); // Inconsistent!

        // When we manually fix the relationship...
        child.setParent(parent);

        // Then: Saving fails with StackOverflowError due to circular reference in equals/hashCode
        assertThatThrownBy(() -> badRepository.save(parent))
                .isInstanceOf(RuntimeException.class)
                .hasCauseInstanceOf(StackOverflowError.class);

        log.info("✓ Demonstrated: Direct collection manipulation and @Data cause issues");
    }

    @Test
    @DisplayName("Comparison: toString() output quality")
    void shouldCompareToStringOutput() {
        // Given: Both types of entities
        BadLombokEntity badParent = new BadLombokEntity();
        badParent.setName("Bad Parent");
        // Note: We can't add children because toString() would cause StackOverflowError

        GoodLombokEntity goodParent = new GoodLombokEntity();
        goodParent.setName("Good Parent");

        GoodLombokChild child = new GoodLombokChild();
        child.setName("Child");
        goodParent.addChild(child);

        // When: Saving
        badParent = badRepository.save(badParent);
        goodParent = goodRepository.save(goodParent);

        // Then: Good entity can safely call toString() even with children
        String goodString = goodParent.toString();
        assertThat(goodString).isNotNull();
        assertThat(goodString).contains("Good Parent");

        log.info("Good entity toString: {}", goodString);
        log.info("✓ Good entity provides clean, safe toString() output");

        // Bad entity toString would fail with children, so we can only test without
        String badString = badParent.toString();
        log.info("Bad entity toString (without children): {}", badString);
        log.info("⚠ Bad entity toString would fail with StackOverflowError if children were added");
    }

    @Test
    @DisplayName("BAD: @Data toString() triggers LazyInitializationException outside transaction")
    void shouldDemonstrateLazyLoadingIssue() {
        // Given: Parent with children (unidirectional relationship to avoid StackOverflowError)
        LazyLoadingDemoParent parent = new LazyLoadingDemoParent();
        parent.setName("Parent");

        LazyLoadingDemoChild child1 = new LazyLoadingDemoChild();
        child1.setName("Child 1");

        LazyLoadingDemoChild child2 = new LazyLoadingDemoChild();
        child2.setName("Child 2");

        parent.getChildren().add(child1);
        parent.getChildren().add(child2);

        // Save and get ID
        parent = lazyDemoRepository.save(parent);
        Long parentId = parent.getId();

        entityManager.flush();
        entityManager.clear(); // Clear persistence context

        // When: Load entity and detach it (simulating outside transaction)
        LazyLoadingDemoParent detachedParent = lazyDemoRepository.findById(parentId).orElseThrow();
        entityManager.detach(detachedParent);

        // Then: Calling toString() tries to access lazy children and throws LazyInitializationException
        log.info("Calling toString() on detached entity with lazy collection...");
        assertThatThrownBy(() -> detachedParent.toString())
                .isInstanceOf(LazyInitializationException.class)
                .hasMessageContaining("no session");

        log.info("✓ Demonstrated: @Data's toString() triggers LazyInitializationException when accessing lazy collections outside transaction");
    }

    @Test
    @DisplayName("GOOD: Proper toString() doesn't trigger lazy loading")
    @Transactional
    void shouldAvoidLazyLoadingWithProperToString() {
        // Given: Parent with children using proper Lombok configuration
        GoodLombokEntity parent = new GoodLombokEntity();
        parent.setName("Parent with Safe toString");

        GoodLombokChild child1 = new GoodLombokChild();
        child1.setName("Safe Child 1");

        GoodLombokChild child2 = new GoodLombokChild();
        child2.setName("Safe Child 2");

        parent.addChild(child1);
        parent.addChild(child2);

        parent = goodRepository.save(parent);
        Long parentId = parent.getId();

        entityManager.flush();
        entityManager.clear(); // Clear persistence context

        // When: Loading entity and calling toString() outside transaction
        GoodLombokEntity loadedParent = goodRepository.findById(parentId).orElseThrow();
        entityManager.detach(loadedParent);

        // Then: toString() works fine because children are excluded
        String result = loadedParent.toString();

        assertThat(result).isNotNull();
        assertThat(result).contains("Parent with Safe toString");
        assertThat(result).doesNotContain("Child"); // Children not included

        // And: No lazy loading exception occurred
        log.info("Good entity toString (detached): {}", result);
        log.info("✓ Demonstrated: Proper @ToString configuration avoids lazy loading issues");
    }
}



