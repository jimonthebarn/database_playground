package de.jotb.databaseplayground.jpa.projections;

import java.math.BigDecimal;

/**
 * Class-based Projection - DTO
 *
 * A simple DTO (Data Transfer Object) with constructor.
 * Spring Data will use the constructor to instantiate the DTO.
 * Field names must match entity fields or use constructor expression in query.
 */
public class EmployeeSummaryDto {

    private final String firstName;
    private final String lastName;
    private final String department;
    private final BigDecimal salary;

    public EmployeeSummaryDto(String firstName, String lastName, String department, BigDecimal salary) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.department = department;
        this.salary = salary;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getDepartment() {
        return department;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    @Override
    public String toString() {
        return "EmployeeSummaryDto{" +
                "firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", department='" + department + '\'' +
                ", salary=" + salary +
                '}';
    }
}
