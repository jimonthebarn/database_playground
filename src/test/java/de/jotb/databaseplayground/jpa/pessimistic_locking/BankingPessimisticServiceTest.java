package de.jotb.databaseplayground.jpa.pessimistic_locking;

import jakarta.persistence.PessimisticLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Testcontainers
@Transactional
@DisplayName("Pessimistic Locking Tests")
class BankingPessimisticServiceTest {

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
    private BankingPessimisticService bankingService;

    @Autowired
    private BankAccountRepository bankAccountRepository;

    @BeforeEach
    void setUp() {
        bankAccountRepository.deleteAll();
    }

    // ===== Basic Operations Tests =====

    @Test
    @DisplayName("Should create bank account successfully")
    void shouldCreateBankAccount() {
        // When
        BankAccount account = bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");

        // Then
        assertThat(account.getId()).isNotNull();
        assertThat(account.getAccountNumber()).isEqualTo("ACC001");
        assertThat(account.getAccountHolder()).isEqualTo("John Doe");
        assertThat(account.getBalance()).isEqualByComparingTo("1000.00");
        assertThat(account.getCurrency()).isEqualTo("EUR");
        assertThat(account.getVersion()).isEqualTo(0L);
    }

    @Test
    @DisplayName("Should throw exception when creating duplicate account")
    void shouldThrowExceptionOnDuplicateAccount() {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");

        // When/Then
        assertThatThrownBy(() ->
                bankingService.createAccount("ACC001", "Jane Smith", new BigDecimal("500.00"), "EUR")
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("Should deposit money successfully")
    void shouldDepositMoney() {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");

        // When
        bankingService.deposit("ACC001", new BigDecimal("500.00"));

        // Then
        BankAccount account = bankingService.getAccount("ACC001");
        assertThat(account.getBalance()).isEqualByComparingTo("1500.00");
    }

    @Test
    @DisplayName("Should withdraw money successfully")
    void shouldWithdrawMoney() throws Exception {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");

        // When
        bankingService.withdraw("ACC001", new BigDecimal("300.00"));

        // Then
        BankAccount account = bankingService.getAccount("ACC001");
        assertThat(account.getBalance()).isEqualByComparingTo("700.00");
    }

    @Test
    @DisplayName("Should throw exception on insufficient funds")
    void shouldThrowExceptionOnInsufficientFunds() {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("500.00"), "EUR");

        // When/Then
        assertThatThrownBy(() ->
                bankingService.withdraw("ACC001", new BigDecimal("1000.00"))
        ).isInstanceOf(BankingPessimisticService.InsufficientFundsException.class)
                .hasMessageContaining("Insufficient funds");
    }

    // ===== Pessimistic Locking Tests =====

    @Test
    @DisplayName("Should transfer money with pessimistic lock")
    void shouldTransferMoneyWithPessimisticLock() throws Exception {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");
        bankingService.createAccount("ACC002", "Jane Smith", new BigDecimal("500.00"), "EUR");

        // When
        bankingService.transferWithPessimisticLock("ACC001", "ACC002", new BigDecimal("300.00"));

        // Then
        BankAccount fromAccount = bankingService.getAccount("ACC001");
        BankAccount toAccount = bankingService.getAccount("ACC002");

        assertThat(fromAccount.getBalance()).isEqualByComparingTo("700.00");
        assertThat(toAccount.getBalance()).isEqualByComparingTo("800.00");
    }

    @Test
    @DisplayName("Should handle concurrent transfers with pessimistic locking")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldHandleConcurrentTransfers(TestReporter testReporter) throws InterruptedException {
        // Given
        bankingService.createAccount("ACC001", "Account 1", new BigDecimal("10000.00"), "EUR");
        bankingService.createAccount("ACC002", "Account 2", new BigDecimal("10000.00"), "EUR");

        int numberOfThreads = 10;
        BigDecimal transferAmount = new BigDecimal("100.00");
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // When - Multiple threads transfer money concurrently
        for (int i = 0; i < numberOfThreads; i++) {
            final boolean direction = i % 2 == 0;
            executorService.submit(() -> {
                try {
                    if (direction) {
                        bankingService.transferWithPessimisticLock("ACC001", "ACC002", transferAmount);
                    } else {
                        bankingService.transferWithPessimisticLock("ACC002", "ACC001", transferAmount);
                    }
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executorService.shutdown();

        // Then
        BankAccount acc1 = bankingService.getAccount("ACC001");
        BankAccount acc2 = bankingService.getAccount("ACC002");

        BigDecimal totalBalance = acc1.getBalance().add(acc2.getBalance());

        // Publish metrics
        testReporter.publishEntry("numberOfThreads", String.valueOf(numberOfThreads));
        testReporter.publishEntry("transferAmount", transferAmount.toString());
        testReporter.publishEntry("successfulTransfers", String.valueOf(successCount.get()));
        testReporter.publishEntry("failedTransfers", String.valueOf(failureCount.get()));
        testReporter.publishEntry("acc1Balance", acc1.getBalance().toString());
        testReporter.publishEntry("acc2Balance", acc2.getBalance().toString());
        testReporter.publishEntry("totalBalance", totalBalance.toString());

        // All operations should succeed with pessimistic locking
        assertThat(successCount.get()).isEqualTo(numberOfThreads);
        assertThat(failureCount.get()).isEqualTo(0);

        // Total balance should remain constant (20000)
        assertThat(totalBalance).isEqualByComparingTo("20000.00");
    }

    @Test
    @DisplayName("Should read balance with pessimistic read lock")
    void shouldReadBalanceWithPessimisticReadLock() {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1500.50"), "EUR");

        // When
        BigDecimal balance = bankingService.getBalanceWithReadLock("ACC001");

        // Then
        assertThat(balance).isEqualByComparingTo("1500.50");
    }

    @Test
    @DisplayName("Should handle NO_WAIT locking gracefully")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldHandleNoWaitLocking() throws InterruptedException {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");

        CountDownLatch lockAcquired = new CountDownLatch(1);
        AtomicReference<Boolean> secondAttemptResult = new AtomicReference<>();
        AtomicReference<Exception> firstThreadException = new AtomicReference<>();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        // When - First thread acquires lock and holds it for 2 seconds
        executor.submit(() -> {
            try {
                lockAcquired.countDown();
                // This method will hold the pessimistic lock within a transaction
                bankingService.holdLockForDuration("ACC001", 2000);
            } catch (Exception e) {
                firstThreadException.set(e);
            }
        });

        // Wait for first thread to start
        lockAcquired.await(1, TimeUnit.SECONDS);

        // Give first thread time to acquire the lock
        Thread.sleep(200);

        // Second thread tries NO_WAIT while first thread holds the lock
        Future<?> secondThreadFuture = executor.submit(() -> {
            try {
                boolean result = bankingService.tryUpdateBalanceNoWait("ACC001", new BigDecimal("2000.00"));
                secondAttemptResult.set(result);
            } catch (Exception e) {
                // Exception thrown means lock could not be acquired - treat as false
                secondAttemptResult.set(false);
            }
        });

        // Wait for second thread to complete
        try {
            secondThreadFuture.get(1, TimeUnit.SECONDS);
        } catch (Exception e) {
            // May timeout, that's ok
        }

        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        // Then - Second attempt should fail immediately because lock is held
        assertThat(firstThreadException.get()).isNull();
        assertThat(secondAttemptResult.get()).isNotNull();
        assertThat(secondAttemptResult.get()).isFalse();
    }

    @Test
    @DisplayName("Should validate positive amounts")
    void shouldValidatePositiveAmounts() {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");

        // When/Then - Deposit
        assertThatThrownBy(() ->
                bankingService.deposit("ACC001", BigDecimal.ZERO)
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be positive");

        // When/Then - Withdraw
        assertThatThrownBy(() ->
                bankingService.withdraw("ACC001", new BigDecimal("-100.00"))
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be positive");

        // When/Then - Transfer
        bankingService.createAccount("ACC002", "Jane Smith", new BigDecimal("500.00"), "EUR");
        assertThatThrownBy(() ->
                bankingService.transferWithPessimisticLock("ACC001", "ACC002", BigDecimal.ZERO)
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be positive");
    }

    @Test
    @DisplayName("Should throw exception when account not found")
    void shouldThrowExceptionWhenAccountNotFound() {
        // When/Then
        assertThatThrownBy(() ->
                bankingService.deposit("NONEXISTENT", new BigDecimal("100.00"))
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    @Test
    @DisplayName("Should handle multiple operations on same account")
    void shouldHandleMultipleOperations() throws Exception {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1000.00"), "EUR");

        // When
        bankingService.deposit("ACC001", new BigDecimal("200.00"));    // 1200
        bankingService.withdraw("ACC001", new BigDecimal("300.00"));   // 900
        bankingService.deposit("ACC001", new BigDecimal("100.00"));    // 1000

        // Then
        BankAccount account = bankingService.getAccount("ACC001");
        assertThat(account.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    @DisplayName("Should maintain data consistency under high contention")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldMaintainConsistencyUnderHighContention(TestReporter testReporter) throws InterruptedException {
        // Given
        bankingService.createAccount("ACC001", "Shared Account", new BigDecimal("0.00"), "EUR");

        int numberOfDeposits = 20;
        BigDecimal depositAmount = new BigDecimal("50.00");
        ExecutorService executor = Executors.newFixedThreadPool(numberOfDeposits);
        CountDownLatch latch = new CountDownLatch(numberOfDeposits);
        AtomicInteger successCount = new AtomicInteger(0);

        // When - Multiple threads deposit to same account
        for (int i = 0; i < numberOfDeposits; i++) {
            executor.submit(() -> {
                try {
                    bankingService.deposit("ACC001", depositAmount);
                    successCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Then
        BankAccount account = bankingService.getAccount("ACC001");
        BigDecimal expectedBalance = depositAmount.multiply(new BigDecimal(numberOfDeposits));

        testReporter.publishEntry("numberOfDeposits", String.valueOf(numberOfDeposits));
        testReporter.publishEntry("depositAmount", depositAmount.toString());
        testReporter.publishEntry("successfulDeposits", String.valueOf(successCount.get()));
        testReporter.publishEntry("finalBalance", account.getBalance().toString());
        testReporter.publishEntry("expectedBalance", expectedBalance.toString());

        assertThat(successCount.get()).isEqualTo(numberOfDeposits);
        assertThat(account.getBalance()).isEqualByComparingTo(expectedBalance);
    }

    @Test
    @DisplayName("Should handle read without lock correctly")
    void shouldHandleReadWithoutLock() {
        // Given
        bankingService.createAccount("ACC001", "John Doe", new BigDecimal("1234.56"), "EUR");

        // When
        BigDecimal balance = bankingService.getBalance("ACC001");

        // Then
        assertThat(balance).isEqualByComparingTo("1234.56");
    }

    @Test
    @DisplayName("Should demonstrate difference between pessimistic and no lock")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldDemonstrateLockingDifference() throws InterruptedException {
        // Given
        bankingService.createAccount("ACC001", "Test Account", new BigDecimal("1000.00"), "EUR");

        // This test demonstrates that pessimistic locks prevent concurrent access
        // while no-lock reads can happen concurrently

        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(2);
        AtomicInteger readCount = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        // Thread 1: Read with pessimistic lock (blocks)
        executor.submit(() -> {
            try {
                startLatch.await();
                BigDecimal balance = bankingService.getBalanceWithReadLock("ACC001");
                Thread.sleep(100); // Simulate processing
                readCount.incrementAndGet();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                doneLatch.countDown();
            }
        });

        // Thread 2: Read without lock (doesn't block)
        executor.submit(() -> {
            try {
                startLatch.await();
                BigDecimal balance = bankingService.getBalance("ACC001");
                readCount.incrementAndGet();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                doneLatch.countDown();
            }
        });

        startLatch.countDown();
        doneLatch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        // Both reads should complete
        assertThat(readCount.get()).isEqualTo(2);
    }
}
