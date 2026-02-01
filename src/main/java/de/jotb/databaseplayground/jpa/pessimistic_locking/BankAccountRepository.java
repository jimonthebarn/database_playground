package de.jotb.databaseplayground.jpa.pessimistic_locking;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Repository demonstrating different pessimistic locking strategies.
 *
 * Pessimistic Lock Modes:
 * - PESSIMISTIC_READ: Shared lock - prevents writes but allows other reads
 * - PESSIMISTIC_WRITE: Exclusive lock - prevents both reads and writes
 * - PESSIMISTIC_FORCE_INCREMENT: Like WRITE but also increments version
 *
 * Lock Timeout Hints (Hibernate-specific):
 * - jakarta.persistence.lock.timeout: Timeout in milliseconds
 * - org.hibernate.lockMode: UPGRADE_NOWAIT for immediate failure
 * - org.hibernate.lockMode: UPGRADE_SKIPLOCKED for skipping locked rows
 */
public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    /**
     * Find by account number without locking (standard read).
     */
    Optional<BankAccount> findByAccountNumber(String accountNumber);

    /**
     * PESSIMISTIC_WRITE: Exclusive lock
     * Use when you need to update the entity and prevent any concurrent access.
     * Other transactions will wait until this transaction commits or rolls back.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ba FROM BankAccount ba WHERE ba.accountNumber = :accountNumber")
    Optional<BankAccount> findByAccountNumberWithPessimisticWrite(@Param("accountNumber") String accountNumber);

    /**
     * PESSIMISTIC_READ: Shared lock
     * Allows other transactions to read but not write.
     * Useful when you want to prevent writes while allowing concurrent reads.
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT ba FROM BankAccount ba WHERE ba.accountNumber = :accountNumber")
    Optional<BankAccount> findByAccountNumberWithPessimisticRead(@Param("accountNumber") String accountNumber);

    /**
     * PESSIMISTIC_FORCE_INCREMENT: Exclusive lock with version increment
     * Like PESSIMISTIC_WRITE but also increments the version field.
     * Useful when you want to force a version change even if no data is modified.
     */
    @Lock(LockModeType.PESSIMISTIC_FORCE_INCREMENT)
    @Query("SELECT ba FROM BankAccount ba WHERE ba.accountNumber = :accountNumber")
    Optional<BankAccount> findByAccountNumberWithPessimisticForceIncrement(@Param("accountNumber") String accountNumber);

    /**
     * Lock with timeout hint.
     * The timeout value is in milliseconds.
     * If the lock cannot be acquired within the timeout, a LockTimeoutException is thrown.
     *
     * PostgreSQL: Hibernate translates this to SET LOCAL lock_timeout
     * MySQL: Uses innodb_lock_wait_timeout
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000")})
    @Query("SELECT ba FROM BankAccount ba WHERE ba.accountNumber = :accountNumber")
    Optional<BankAccount> findByAccountNumberWithTimeout(@Param("accountNumber") String accountNumber);

    /**
     * Lock with NOWAIT hint.
     * If the lock cannot be acquired immediately, throw an exception instead of waiting.
     *
     * For PostgreSQL, this uses FOR UPDATE NOWAIT
     * JPA spec: timeout value of 0 means no wait
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "0")})
    @Query("SELECT ba FROM BankAccount ba WHERE ba.accountNumber = :accountNumber")
    Optional<BankAccount> findByAccountNumberWithNoWait(@Param("accountNumber") String accountNumber);

    /**
     * Lock with SKIP LOCKED using native query (RECOMMENDED for PostgreSQL).
     * Skips rows that are already locked by other transactions.
     * This is useful for job queue patterns where multiple workers process items.
     *
     * PostgreSQL: Uses FOR UPDATE SKIP LOCKED
     * This is the most reliable way to use SKIP LOCKED as it uses database-specific syntax.
     */
    @Query(value = "SELECT * FROM bank_account WHERE account_number = :accountNumber FOR UPDATE SKIP LOCKED",
           nativeQuery = true)
    Optional<BankAccount> findByAccountNumberWithSkipLocked(@Param("accountNumber") String accountNumber);

    /**
     * Lock with NOWAIT using native query (alternative to JPA hint).
     * More explicit and database-specific than using JPA hints.
     *
     * PostgreSQL: Uses FOR UPDATE NOWAIT
     */
    @Query(value = "SELECT * FROM bank_account WHERE account_number = :accountNumber FOR UPDATE NOWAIT",
           nativeQuery = true)
    Optional<BankAccount> findByAccountNumberWithNoWaitNative(@Param("accountNumber") String accountNumber);
}
