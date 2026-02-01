package de.jotb.databaseplayground.jpa.projections;

import java.math.BigDecimal;

/**
 * Dynamic Projection - Can be used with different return types
 *
 * This interface demonstrates nesting and more complex projections.
 */
public interface EmployeeDepartmentView {
    String getDepartment();
    String getPosition();
    BigDecimal getSalary();

    // Nested projection would work with relationships
    // DepartmentInfo getDepartmentInfo();
}
