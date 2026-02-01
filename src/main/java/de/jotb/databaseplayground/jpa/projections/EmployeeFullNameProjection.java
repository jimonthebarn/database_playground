package de.jotb.databaseplayground.jpa.projections;

import org.springframework.beans.factory.annotation.Value;

/**
 * Interface-based Projection - Open Projection with SpEL
 *
 * Uses @Value with SpEL expressions to compute derived values.
 * Can combine multiple fields into computed properties.
 * Less efficient than closed projections as it may fetch more data.
 */
public interface EmployeeFullNameProjection {

    @Value("#{target.firstName + ' ' + target.lastName}")
    String getFullName();

    String getEmail();

    String getDepartment();
}
