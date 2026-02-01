package de.jotb.databaseplayground.jpa.projections;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Repository demonstrating various projection techniques in Spring Data JPA:
 *
 * 1. Interface-based Projections (Closed)
 * 2. Interface-based Projections (Open with SpEL)
 * 3. Class-based Projections (DTOs)
 * 4. Record-based Projections
 * 5. Dynamic Projections
 * 6. Projections with custom queries
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    // ===== Interface-based Closed Projections =====

    /**
     * Returns only specific fields using interface projection.
     * SQL will only SELECT firstName, lastName, email.
     */
    List<EmployeeNameProjection> findAllProjectedBy();

    /**
     * Find by department with interface projection.
     */
    List<EmployeeNameProjection> findByDepartment(String department);

    /**
     * Find single employee by email with projection.
     */
    Optional<EmployeeNameProjection> findProjectedByEmail(String email);

    // ===== Interface-based Open Projections with SpEL =====

    /**
     * Returns computed full name using SpEL expression.
     */
    List<EmployeeFullNameProjection> findAllFullNameProjectedBy();

    /**
     * Find by department with computed full name.
     */
    List<EmployeeFullNameProjection> findFullNameProjectionByDepartment(String department);

    // ===== Class-based Projections (DTOs) =====

    /**
     * Returns DTO using constructor expression in JPQL.
     * Explicitly defines what to select.
     */
    @Query("SELECT new de.jotb.databaseplayground.jpa.projections.EmployeeSummaryDto(" +
           "e.firstName, e.lastName, e.department, e.salary) " +
           "FROM Employee e")
    List<EmployeeSummaryDto> findAllSummaries();

    /**
     * DTO projection with filter.
     */
    @Query("SELECT new de.jotb.databaseplayground.jpa.projections.EmployeeSummaryDto(" +
           "e.firstName, e.lastName, e.department, e.salary) " +
           "FROM Employee e WHERE e.department = :department")
    List<EmployeeSummaryDto> findSummariesByDepartment(@Param("department") String department);

    /**
     * DTO projection with salary filter.
     */
    @Query("SELECT new de.jotb.databaseplayground.jpa.projections.EmployeeSummaryDto(" +
           "e.firstName, e.lastName, e.department, e.salary) " +
           "FROM Employee e WHERE e.salary > :minSalary ORDER BY e.salary DESC")
    List<EmployeeSummaryDto> findHighEarnersAbove(@Param("minSalary") BigDecimal minSalary);

    // ===== Record-based Projections =====

    /**
     * Returns Java Record as projection.
     * Works similarly to DTO but with record syntax.
     */
    @Query("SELECT new de.jotb.databaseplayground.jpa.projections.EmployeeContactInfo(" +
           "e.firstName, e.lastName, e.email, e.phoneNumber) " +
           "FROM Employee e")
    List<EmployeeContactInfo> findAllContactInfo();

    /**
     * Record projection with filter.
     */
    @Query("SELECT new de.jotb.databaseplayground.jpa.projections.EmployeeContactInfo(" +
           "e.firstName, e.lastName, e.email, e.phoneNumber) " +
           "FROM Employee e WHERE e.city = :city")
    List<EmployeeContactInfo> findContactInfoByCity(@Param("city") String city);

    // ===== Dynamic Projections =====

    /**
     * Dynamic projection - return type can be specified at call time.
     * Allows querying with different projections from the same method.
     *
     * Usage:
     * - employeeRepository.findByEmail("john@example.com", EmployeeNameProjection.class)
     * - employeeRepository.findByEmail("john@example.com", Employee.class)
     */
    <T> Optional<T> findByEmail(String email, Class<T> type);

    /**
     * Dynamic projection with list result.
     */
    <T> List<T> findByDepartment(String department, Class<T> type);

    /**
     * Dynamic projection with filter.
     */
    <T> List<T> findBySalaryGreaterThan(BigDecimal salary, Class<T> type);

    // ===== Projections with Native Queries =====

    /**
     * Native query returning interface projection.
     * Spring Data will map result columns to interface methods.
     */
    @Query(value = "SELECT first_name as firstName, last_name as lastName, email " +
                   "FROM employee WHERE department = :department",
           nativeQuery = true)
    List<EmployeeNameProjection> findByDepartmentNative(@Param("department") String department);

    // ===== Aggregation Projections =====

    /**
     * Projection for aggregated data.
     */
    @Query("SELECT e.department as department, AVG(e.salary) as averageSalary, COUNT(e) as employeeCount " +
           "FROM Employee e GROUP BY e.department")
    List<DepartmentStatistics> getDepartmentStatistics();

    /**
     * Interface for aggregation projection.
     */
    interface DepartmentStatistics {
        String getDepartment();
        BigDecimal getAverageSalary();
        Long getEmployeeCount();
    }

    // ===== Scalar Projections =====

    /**
     * Returns only emails (single field).
     */
    @Query("SELECT e.email FROM Employee e WHERE e.department = :department")
    List<String> findEmailsByDepartment(@Param("department") String department);

    /**
     * Returns distinct departments.
     */
    @Query("SELECT DISTINCT e.department FROM Employee e ORDER BY e.department")
    List<String> findAllDepartments();

    /**
     * Returns tuple-like result (Object array).
     */
    @Query("SELECT e.department, COUNT(e), AVG(e.salary) FROM Employee e GROUP BY e.department")
    List<Object[]> getDepartmentSummary();

    // ===== Method Name Query with Projection =====

    /**
     * Derived query with projection.
     */
    List<EmployeeDepartmentView> findByCity(String city);

    /**
     * Derived query returning partial entity.
     */
    List<EmployeeContactInfo> findContactInfoByDepartment(String department);
}
