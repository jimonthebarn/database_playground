package de.jotb.databaseplayground.jpa.projections;

/**
 * Interface-based Projection - Closed Projection
 *
 * Only retrieves specific fields (firstName, lastName, email).
 * Spring Data will generate a proxy that only queries these fields.
 * This is the most efficient projection type.
 */
public interface EmployeeNameProjection {
    String getFirstName();
    String getLastName();
    String getEmail();
}
