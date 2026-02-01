package de.jotb.databaseplayground.jpa.projections;

import java.math.BigDecimal;

/**
 * Record-based Projection (Java 14+)
 *
 * Modern approach using Java Records.
 * Immutable, concise, and type-safe.
 * Spring Data supports records as projection targets.
 */
public record EmployeeContactInfo(
        String firstName,
        String lastName,
        String email,
        String phoneNumber
) {
}
