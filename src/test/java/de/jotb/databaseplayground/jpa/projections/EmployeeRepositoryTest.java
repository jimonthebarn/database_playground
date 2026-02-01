package de.jotb.databaseplayground.jpa.projections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("EmployeeRepository Projections Tests")
class EmployeeRepositoryTest {

    @SuppressWarnings("resource")
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.liquibase.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @Autowired
    private EmployeeRepository employeeRepository;

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAll();

        // Create test employees
        employeeRepository.saveAll(List.of(
                new Employee("John", "Doe", "john.doe@company.com", "Engineering",
                        "Senior Developer", new BigDecimal("85000"), "+1-555-0101",
                        "123 Main St", "New York", "USA", LocalDateTime.now().minusYears(3)),
                new Employee("Jane", "Smith", "jane.smith@company.com", "Engineering",
                        "Tech Lead", new BigDecimal("95000"), "+1-555-0102",
                        "456 Oak Ave", "New York", "USA", LocalDateTime.now().minusYears(5)),
                new Employee("Bob", "Johnson", "bob.johnson@company.com", "Sales",
                        "Sales Manager", new BigDecimal("75000"), "+1-555-0103",
                        "789 Pine Rd", "San Francisco", "USA", LocalDateTime.now().minusYears(2)),
                new Employee("Alice", "Williams", "alice.williams@company.com", "HR",
                        "HR Specialist", new BigDecimal("65000"), "+1-555-0104",
                        "321 Elm St", "Los Angeles", "USA", LocalDateTime.now().minusYears(1)),
                new Employee("Charlie", "Brown", "charlie.brown@company.com", "Engineering",
                        "Junior Developer", new BigDecimal("60000"), "+1-555-0105",
                        "654 Maple Dr", "San Francisco", "USA", LocalDateTime.now().minusMonths(6))
        ));
    }

    // ===== Interface-based Closed Projections Tests =====

    @Test
    @DisplayName("Should fetch only specific fields using interface projection")
    void shouldFetchWithInterfaceProjection() {
        // When
        List<EmployeeNameProjection> projections = employeeRepository.findAllProjectedBy();

        // Then
        assertThat(projections).hasSize(5);
        assertThat(projections).allSatisfy(projection -> {
            assertThat(projection.getFirstName()).isNotNull();
            assertThat(projection.getLastName()).isNotNull();
            assertThat(projection.getEmail()).isNotNull();
        });

        // Verify we can access the data
        EmployeeNameProjection first = projections.get(0);
        assertThat(first.getFirstName()).isNotEmpty();
        assertThat(first.getEmail()).contains("@");
    }

    @Test
    @DisplayName("Should filter with interface projection")
    void shouldFilterWithInterfaceProjection() {
        // When
        List<EmployeeNameProjection> engineering = employeeRepository.findByDepartment("Engineering");

        // Then
        assertThat(engineering).hasSize(3);
        assertThat(engineering)
                .allSatisfy(proj -> assertThat(proj.getEmail()).isNotNull());
    }

    @Test
    @DisplayName("Should find single result with projection")
    void shouldFindSingleWithProjection() {
        // When
        Optional<EmployeeNameProjection> projection =
                employeeRepository.findProjectedByEmail("john.doe@company.com");

        // Then
        assertThat(projection).isPresent();
        assertThat(projection.get().getFirstName()).isEqualTo("John");
        assertThat(projection.get().getLastName()).isEqualTo("Doe");
    }

    // ===== Interface-based Open Projections with SpEL Tests =====

    @Test
    @DisplayName("Should compute full name using SpEL expression")
    void shouldComputeFullNameWithSpEL() {
        // When
        List<EmployeeFullNameProjection> projections =
                employeeRepository.findAllFullNameProjectedBy();

        // Then
        assertThat(projections).hasSize(5);
        assertThat(projections).anySatisfy(projection -> {
            assertThat(projection.getFullName()).contains(" ");
            assertThat(projection.getFullName()).isEqualTo(
                    projection.getFullName().split(" ")[0] + " " + projection.getFullName().split(" ")[1]
            );
        });
    }

    @Test
    @DisplayName("Should filter and compute with SpEL projection")
    void shouldFilterAndComputeWithSpEL() {
        // When
        List<EmployeeFullNameProjection> engineering =
                employeeRepository.findFullNameProjectionByDepartment("Engineering");

        // Then
        assertThat(engineering).hasSize(3);
        assertThat(engineering).allSatisfy(projection -> {
            assertThat(projection.getFullName()).contains(" ");
            assertThat(projection.getDepartment()).isEqualTo("Engineering");
        });
    }

    // ===== Class-based Projections (DTOs) Tests =====

    @Test
    @DisplayName("Should return DTO projection with constructor expression")
    void shouldReturnDtoProjection() {
        // When
        List<EmployeeSummaryDto> summaries = employeeRepository.findAllSummaries();

        // Then
        assertThat(summaries).hasSize(5);
        assertThat(summaries).allSatisfy(dto -> {
            assertThat(dto.getFirstName()).isNotNull();
            assertThat(dto.getLastName()).isNotNull();
            assertThat(dto.getDepartment()).isNotNull();
            assertThat(dto.getSalary()).isPositive();
        });
    }

    @Test
    @DisplayName("Should filter with DTO projection")
    void shouldFilterWithDtoProjection() {
        // When
        List<EmployeeSummaryDto> sales = employeeRepository.findSummariesByDepartment("Sales");

        // Then
        assertThat(sales).hasSize(1);
        assertThat(sales.get(0).getDepartment()).isEqualTo("Sales");
        assertThat(sales.get(0).getFirstName()).isEqualTo("Bob");
    }

    @Test
    @DisplayName("Should find high earners with DTO projection")
    void shouldFindHighEarnersWithDto() {
        // When
        List<EmployeeSummaryDto> highEarners =
                employeeRepository.findHighEarnersAbove(new BigDecimal("70000"));

        // Then
        assertThat(highEarners).hasSize(3);
        assertThat(highEarners).allSatisfy(dto ->
                assertThat(dto.getSalary()).isGreaterThan(new BigDecimal("70000"))
        );
        // Should be ordered by salary descending
        assertThat(highEarners.get(0).getSalary())
                .isGreaterThanOrEqualTo(highEarners.get(1).getSalary());
    }

    // ===== Record-based Projections Tests =====

    @Test
    @DisplayName("Should return record projection")
    void shouldReturnRecordProjection() {
        // When
        List<EmployeeContactInfo> contacts = employeeRepository.findAllContactInfo();

        // Then
        assertThat(contacts).hasSize(5);
        assertThat(contacts).allSatisfy(contact -> {
            assertThat(contact.firstName()).isNotNull();
            assertThat(contact.lastName()).isNotNull();
            assertThat(contact.email()).isNotNull();
            assertThat(contact.phoneNumber()).isNotNull();
        });
    }

    @Test
    @DisplayName("Should filter with record projection")
    void shouldFilterWithRecordProjection() {
        // When
        List<EmployeeContactInfo> nyContacts =
                employeeRepository.findContactInfoByCity("New York");

        // Then
        assertThat(nyContacts).hasSize(2);
        assertThat(nyContacts).allSatisfy(contact -> {
            assertThat(contact.email()).contains("@company.com");
            assertThat(contact.phoneNumber()).startsWith("+1");
        });
    }

    // ===== Dynamic Projections Tests =====

    @Test
    @DisplayName("Should use dynamic projection with interface")
    void shouldUseDynamicProjectionWithInterface() {
        // When - Request with interface projection
        Optional<EmployeeNameProjection> projection =
                employeeRepository.findByEmail("jane.smith@company.com", EmployeeNameProjection.class);

        // Then
        assertThat(projection).isPresent();
        assertThat(projection.get().getFirstName()).isEqualTo("Jane");
        assertThat(projection.get().getLastName()).isEqualTo("Smith");
    }

    @Test
    @DisplayName("Should use dynamic projection with full entity")
    void shouldUseDynamicProjectionWithEntity() {
        // When - Request with full entity
        Optional<Employee> employee =
                employeeRepository.findByEmail("jane.smith@company.com", Employee.class);

        // Then
        assertThat(employee).isPresent();
        assertThat(employee.get().getFirstName()).isEqualTo("Jane");
        assertThat(employee.get().getSalary()).isEqualByComparingTo("95000");
        assertThat(employee.get().getAddress()).isNotNull();
    }

    @Test
    @DisplayName("Should use dynamic projection for list results")
    void shouldUseDynamicProjectionForList() {
        // When - Request with interface projection
        List<EmployeeNameProjection> nameProjections =
                employeeRepository.findByDepartment("Engineering", EmployeeNameProjection.class);

        // Then
        assertThat(nameProjections).hasSize(3);

        // When - Request with different projection
        List<EmployeeDepartmentView> deptViews =
                employeeRepository.findByDepartment("Engineering", EmployeeDepartmentView.class);

        // Then
        assertThat(deptViews).hasSize(3);
        assertThat(deptViews).allSatisfy(view -> {
            assertThat(view.getDepartment()).isEqualTo("Engineering");
            assertThat(view.getPosition()).isNotNull();
            assertThat(view.getSalary()).isPositive();
        });
    }

    @Test
    @DisplayName("Should use dynamic projection with salary filter")
    void shouldUseDynamicProjectionWithFilter() {
        // When
        List<EmployeeNameProjection> highEarners =
                employeeRepository.findBySalaryGreaterThan(
                        new BigDecimal("80000"), EmployeeNameProjection.class);

        // Then
        assertThat(highEarners).hasSize(2);
    }

    // ===== Native Query Projections Tests =====

    @Test
    @DisplayName("Should use projection with native query")
    void shouldUseProjectionWithNativeQuery() {
        // When
        List<EmployeeNameProjection> engineering =
                employeeRepository.findByDepartmentNative("Engineering");

        // Then
        assertThat(engineering).hasSize(3);
        assertThat(engineering).allSatisfy(projection -> {
            assertThat(projection.getFirstName()).isNotNull();
            assertThat(projection.getLastName()).isNotNull();
            assertThat(projection.getEmail()).contains("@");
        });
    }

    // ===== Aggregation Projections Tests =====

    @Test
    @DisplayName("Should return aggregated statistics with projection")
    void shouldReturnAggregatedStatistics() {
        // When
        List<EmployeeRepository.DepartmentStatistics> stats =
                employeeRepository.getDepartmentStatistics();

        // Then
        assertThat(stats).hasSize(3); // Engineering, Sales, HR
        assertThat(stats).allSatisfy(stat -> {
            assertThat(stat.getDepartment()).isNotNull();
            assertThat(stat.getAverageSalary()).isPositive();
            assertThat(stat.getEmployeeCount()).isPositive();
        });

        // Find Engineering statistics
        Optional<EmployeeRepository.DepartmentStatistics> engStats = stats.stream()
                .filter(s -> "Engineering".equals(s.getDepartment()))
                .findFirst();

        assertThat(engStats).isPresent();
        assertThat(engStats.get().getEmployeeCount()).isEqualTo(3);
        // Average should be (85000 + 95000 + 60000) / 3 = 80000
        assertThat(engStats.get().getAverageSalary()).isEqualByComparingTo("80000");
    }

    // ===== Scalar Projections Tests =====

    @Test
    @DisplayName("Should return scalar projection (single field)")
    void shouldReturnScalarProjection() {
        // When
        List<String> emails = employeeRepository.findEmailsByDepartment("Engineering");

        // Then
        assertThat(emails).hasSize(3);
        assertThat(emails).allMatch(email -> email.contains("@company.com"));
    }

    @Test
    @DisplayName("Should return distinct departments")
    void shouldReturnDistinctDepartments() {
        // When
        List<String> departments = employeeRepository.findAllDepartments();

        // Then
        assertThat(departments).hasSize(3);
        assertThat(departments).containsExactlyInAnyOrder("Engineering", "Sales", "HR");
    }

    @Test
    @DisplayName("Should return tuple-like results")
    void shouldReturnTupleResults() {
        // When
        List<Object[]> summary = employeeRepository.getDepartmentSummary();

        // Then
        assertThat(summary).hasSize(3);
        assertThat(summary).allSatisfy(row -> {
            assertThat(row).hasSize(3);
            assertThat(row[0]).isInstanceOf(String.class); // department
            assertThat(row[1]).isInstanceOf(Long.class); // count
            assertThat(row[2]).isInstanceOf(BigDecimal.class); // average salary
        });
    }

    // ===== Derived Query Method with Projection Tests =====

    @Test
    @DisplayName("Should use derived query with projection")
    void shouldUseDerivedQueryWithProjection() {
        // When
        List<EmployeeDepartmentView> sfEmployees = employeeRepository.findByCity("San Francisco");

        // Then
        assertThat(sfEmployees).hasSize(2);
        assertThat(sfEmployees).allSatisfy(view -> {
            assertThat(view.getDepartment()).isNotNull();
            assertThat(view.getPosition()).isNotNull();
            assertThat(view.getSalary()).isPositive();
        });
    }

    @Test
    @DisplayName("Should use derived query with record projection")
    void shouldUseDerivedQueryWithRecordProjection() {
        // When
        List<EmployeeContactInfo> hrContacts =
                employeeRepository.findContactInfoByDepartment("HR");

        // Then
        assertThat(hrContacts).hasSize(1);
        assertThat(hrContacts.get(0).firstName()).isEqualTo("Alice");
        assertThat(hrContacts.get(0).email()).isEqualTo("alice.williams@company.com");
    }

    // ===== Performance Comparison Test =====

    @Test
    @DisplayName("Should demonstrate projection performance benefit")
    void shouldDemonstrateProjectionPerformance() {
        // This test demonstrates that projections fetch fewer columns

        // When - Fetch with projection (only 3 fields)
        List<EmployeeNameProjection> projections = employeeRepository.findAllProjectedBy();

        // Then - We get the data we need
        assertThat(projections).hasSize(5);

        // When - Fetch full entities (all fields)
        List<Employee> fullEntities = employeeRepository.findAll();

        // Then - We get all data
        assertThat(fullEntities).hasSize(5);
        assertThat(fullEntities.get(0).getAddress()).isNotNull();

        // Note: In a real application, projections would show measurable performance
        // improvement especially with:
        // - Large number of columns
        // - LOB fields (CLOB, BLOB)
        // - Many rows
        // - Network latency
    }
}
