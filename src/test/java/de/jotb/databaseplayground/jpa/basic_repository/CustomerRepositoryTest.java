package de.jotb.databaseplayground.jpa.basic_repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Testcontainers
@DisplayName("CustomerRepository Tests")
class CustomerRepositoryTest {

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
    private CustomerRepository customerRepository;

    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        customerRepository.deleteAll();

        testCustomer = new Customer(
                "Max",
                "Mustermann",
                LocalDate.of(1990, 5, 15),
                "max.mustermann@example.com"
        );
    }

    @Test
    @DisplayName("Should save customer successfully")
    void shouldSaveCustomer() {
        // When
        Customer savedCustomer = customerRepository.save(testCustomer);

        // Then
        assertThat(savedCustomer)
                .isNotNull()
                .satisfies(customer -> {
                    assertThat(customer.getId()).isNotNull();
                    assertThat(customer.getFirstname()).isEqualTo("Max");
                    assertThat(customer.getLastname()).isEqualTo("Mustermann");
                    assertThat(customer.getDateOfBirth()).isEqualTo(LocalDate.of(1990, 5, 15));
                    assertThat(customer.getEmail()).isEqualTo("max.mustermann@example.com");
                    assertThat(customer.getCreatedAt()).isNotNull();
                    assertThat(customer.getUpdatedAt()).isNotNull();
                });
    }

    @Test
    @DisplayName("Should find customer by id")
    void shouldFindCustomerById() {
        // Given
        Customer savedCustomer = customerRepository.save(testCustomer);

        // When
        Optional<Customer> foundCustomer = customerRepository.findById(savedCustomer.getId());

        // Then
        assertThat(foundCustomer)
                .isPresent()
                .hasValueSatisfying(customer -> {
                    assertThat(customer.getId()).isEqualTo(savedCustomer.getId());
                    assertThat(customer.getEmail()).isEqualTo("max.mustermann@example.com");
                });
    }

    @Test
    @DisplayName("Should find customer by email")
    void shouldFindCustomerByEmail() {
        // Given
        customerRepository.save(testCustomer);

        // When
        Optional<Customer> foundCustomer = customerRepository.findByEmail("max.mustermann@example.com");

        // Then
        assertThat(foundCustomer)
                .isPresent()
                .hasValueSatisfying(customer -> {
                    assertThat(customer.getFirstname()).isEqualTo("Max");
                    assertThat(customer.getLastname()).isEqualTo("Mustermann");
                });
    }

    @Test
    @DisplayName("Should return empty when customer not found by email")
    void shouldReturnEmptyWhenCustomerNotFoundByEmail() {
        // When
        Optional<Customer> foundCustomer = customerRepository.findByEmail("notexist@example.com");

        // Then
        assertThat(foundCustomer).isEmpty();
    }

    @Test
    @DisplayName("Should find all customers")
    void shouldFindAllCustomers() {
        // Given
        Customer customer2 = new Customer(
                "Erika",
                "Musterfrau",
                LocalDate.of(1985, 8, 20),
                "erika.musterfrau@example.com"
        );
        customerRepository.save(testCustomer);
        customerRepository.save(customer2);

        // When
        List<Customer> allCustomers = customerRepository.findAll();

        // Then
        assertThat(allCustomers).hasSize(2);
        assertThat(allCustomers).extracting(Customer::getEmail)
                .containsExactlyInAnyOrder("max.mustermann@example.com", "erika.musterfrau@example.com");
    }

    @Test
    @DisplayName("Should update customer")
    void shouldUpdateCustomer() throws InterruptedException {
        // Given
        Customer savedCustomer = customerRepository.saveAndFlush(testCustomer);
        Long customerId = savedCustomer.getId();
        LocalDateTime createdAt = savedCustomer.getCreatedAt();

        // Wait a bit to ensure updatedAt will be different
        MILLISECONDS.sleep(100);

        // When
        savedCustomer.setFirstname("Maximilian");
        savedCustomer.setEmail("maximilian.mustermann@example.com");
        Customer updatedCustomer = customerRepository.saveAndFlush(savedCustomer);

        // Then
        assertThat(updatedCustomer)
                .satisfies(customer -> {
                    assertThat(customer.getId()).isEqualTo(customerId);
                    assertThat(customer.getFirstname()).isEqualTo("Maximilian");
                    assertThat(customer.getEmail()).isEqualTo("maximilian.mustermann@example.com");
                    assertThat(customer.getUpdatedAt()).isAfter(createdAt);
                });
    }

    @Test
    @DisplayName("Should delete customer")
    void shouldDeleteCustomer() {
        // Given
        Customer savedCustomer = customerRepository.save(testCustomer);
        Long customerId = savedCustomer.getId();

        // When
        customerRepository.deleteById(customerId);

        // Then
        Optional<Customer> deletedCustomer = customerRepository.findById(customerId);
        assertThat(deletedCustomer).isEmpty();
    }

    @Test
    @DisplayName("Should count customers")
    void shouldCountCustomers() {
        // Given
        Customer customer2 = new Customer(
                "Erika",
                "Musterfrau",
                LocalDate.of(1985, 8, 20),
                "erika.musterfrau@example.com"
        );
        customerRepository.save(testCustomer);
        customerRepository.save(customer2);

        // When
        long count = customerRepository.count();

        // Then
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Should check if customer exists by id")
    void shouldCheckIfCustomerExistsById() {
        // Given
        Customer savedCustomer = customerRepository.save(testCustomer);

        // When
        boolean exists = customerRepository.existsById(savedCustomer.getId());

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should enforce unique email constraint")
    void shouldEnforceUniqueEmailConstraint() {
        // Given
        customerRepository.save(testCustomer);

        Customer duplicateEmailCustomer = new Customer(
                "John",
                "Doe",
                LocalDate.of(1995, 3, 10),
                "max.mustermann@example.com" // Same email
        );

        // When & Then
        assertThatThrownBy(() -> {
            customerRepository.save(duplicateEmailCustomer);
            customerRepository.flush(); // Force flush to trigger constraint
        })
                .isInstanceOf(Exception.class)
                .hasMessageContaining("unique");
    }

    @Test
    @DisplayName("Should set timestamps automatically on create")
    void shouldSetTimestampsOnCreate() {
        // When
        Customer savedCustomer = customerRepository.save(testCustomer);

        // Then
        assertThat(savedCustomer)
                .satisfies(customer -> {
                    assertThat(customer.getCreatedAt())
                            .isNotNull()
                            .isEqualTo(customer.getUpdatedAt());
                    assertThat(customer.getUpdatedAt()).isNotNull();
                });
    }
}
