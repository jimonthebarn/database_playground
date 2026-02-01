package de.jotb.databaseplayground.jpa.pessimistic_locking;

import jakarta.persistence.LockModeType;
import jakarta.persistence.PessimisticLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Service demonstrating pessimistic locking strategies.
 *
 * Pessimistic Locking vs Optimistic Locking:
 *
 * Pessimistic Locking:
 * - Locks immediately on read
 * - Prevents concurrent access
 * - Better for high contention
 * - Lower throughput, higher consistency
 * - Risk of deadlocks
 *
 * Optimistic Locking:
 * - No locks on read
 * - Detects conflicts on write
 * - Better for low contention
 * - Higher throughput, may fail
 * - No deadlocks
 */
@Service
public class BankingPessimisticService {

    private static final Logger log = LoggerFactory.getLogger(BankingPessimisticService.class);

    private final BankAccountRepository bankAccountRepository;

    public BankingPessimisticService(BankAccountRepository bankAccountRepository) {
        this.bankAccountRepository = bankAccountRepository;
    }

    /**
     * Example 1: Create account (no locking needed for new entities).
     */
    @Transactional
    public BankAccount createAccount(String accountNumber, String accountHolder, BigDecimal initialBalance, String currency) {
        log.info("Creating account: {}", accountNumber);

        if (bankAccountRepository.findByAccountNumber(accountNumber).isPresent()) {
            throw new IllegalArgumentException("Account already exists: " + accountNumber);
        }

        BankAccount account = new BankAccount(accountNumber, accountHolder, initialBalance, currency);
        return bankAccountRepository.save(account);
    }

    /**
     * Example 2: Transfer with PESSIMISTIC_WRITE lock.
     * This ensures no other transaction can read or modify the accounts
     * while the transfer is in progress.
     *
     * Use case: Critical money transfers where consistency is paramount.
     */
    @Transactional
    public void transferWithPessimisticLock(String fromAccountNumber, String toAccountNumber, BigDecimal amount)
            throws InsufficientFundsException {
        log.info("Transfer with pessimistic lock: {} -> {}, amount: {}", fromAccountNumber, toAccountNumber, amount);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        // Acquire pessimistic write locks on both accounts
        // The order matters to prevent deadlocks - always lock in the same order
        BankAccount fromAccount = lockAccountInOrder(fromAccountNumber, toAccountNumber)
            ? bankAccountRepository.findByAccountNumberWithPessimisticWrite(fromAccountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Source account not found"))
            : bankAccountRepository.findByAccountNumberWithPessimisticWrite(toAccountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Destination account not found"));

        BankAccount toAccount = lockAccountInOrder(fromAccountNumber, toAccountNumber)
            ? bankAccountRepository.findByAccountNumberWithPessimisticWrite(toAccountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Destination account not found"))
            : bankAccountRepository.findByAccountNumberWithPessimisticWrite(fromAccountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Source account not found"));

        // Swap if we locked in different order
        if (!lockAccountInOrder(fromAccountNumber, toAccountNumber)) {
            BankAccount temp = fromAccount;
            fromAccount = toAccount;
            toAccount = temp;
        }

        // Perform transfer
        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds in account: " + fromAccountNumber);
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(amount));
        toAccount.setBalance(toAccount.getBalance().add(amount));

        bankAccountRepository.save(fromAccount);
        bankAccountRepository.save(toAccount);

        log.info("Transfer completed. From: {}, To: {}", fromAccount.getBalance(), toAccount.getBalance());
    }

    /**
     * Helper method to determine lock order to prevent deadlocks.
     * Always lock accounts in alphabetical order by account number.
     */
    private boolean lockAccountInOrder(String account1, String account2) {
        return account1.compareTo(account2) < 0;
    }

    /**
     * Example 3: Read with PESSIMISTIC_READ lock.
     * Allows other transactions to read but prevents writes.
     * Useful for generating reports while preventing data changes.
     */
    @Transactional
    public BigDecimal getBalanceWithReadLock(String accountNumber) {
        log.info("Reading balance with pessimistic read lock: {}", accountNumber);

        BankAccount account = bankAccountRepository.findByAccountNumberWithPessimisticRead(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        return account.getBalance();
    }

    /**
     * Example 4: Update with timeout.
     * If lock cannot be acquired within timeout, an exception is thrown.
     * Prevents indefinite waiting.
     */
    @Transactional
    public void updateBalanceWithTimeout(String accountNumber, BigDecimal newBalance) {
        log.info("Updating balance with timeout: {}", accountNumber);

        try {
            BankAccount account = bankAccountRepository.findByAccountNumberWithTimeout(accountNumber)
                    .orElseThrow(() -> new IllegalArgumentException("Account not found"));

            account.setBalance(newBalance);
            bankAccountRepository.save(account);

            log.info("Balance updated to: {}", newBalance);
        } catch (PessimisticLockException e) {
            log.error("Could not acquire lock within timeout for account: {}", accountNumber);
            throw new LockAcquisitionException("Lock timeout exceeded", e);
        }
    }

    /**
     * Example 5: NO_WAIT locking.
     * Fails immediately if lock is not available.
     * Useful for high-throughput systems where waiting is not acceptable.
     */
    @Transactional
    public boolean tryUpdateBalanceNoWait(String accountNumber, BigDecimal newBalance) {
        log.info("Trying to update balance with NO_WAIT: {}", accountNumber);

        try {
            BankAccount account = bankAccountRepository.findByAccountNumberWithNoWait(accountNumber)
                    .orElseThrow(() -> new IllegalArgumentException("Account not found"));

            account.setBalance(newBalance);
            bankAccountRepository.save(account);

            log.info("Balance updated successfully");
            return true;
        } catch (PessimisticLockException e) {
            log.warn("Could not acquire lock immediately for account: {}", accountNumber);
            return false;
        }
    }

    /**
     * Example 6: Deposit with pessimistic write lock.
     */
    @Transactional
    public void deposit(String accountNumber, BigDecimal amount) {
        log.info("Deposit with pessimistic lock: {}, amount: {}", accountNumber, amount);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        BankAccount account = bankAccountRepository.findByAccountNumberWithPessimisticWrite(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        account.setBalance(account.getBalance().add(amount));
        bankAccountRepository.save(account);

        log.info("New balance: {}", account.getBalance());
    }

    /**
     * Example 7: Withdraw with pessimistic write lock.
     */
    @Transactional
    public void withdraw(String accountNumber, BigDecimal amount) throws InsufficientFundsException {
        log.info("Withdraw with pessimistic lock: {}, amount: {}", accountNumber, amount);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        BankAccount account = bankAccountRepository.findByAccountNumberWithPessimisticWrite(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        account.setBalance(account.getBalance().subtract(amount));
        bankAccountRepository.save(account);

        log.info("New balance: {}", account.getBalance());
    }

    /**
     * Example 8: Read-only access without locks.
     */
    @Transactional(readOnly = true)
    public BankAccount getAccount(String accountNumber) {
        log.info("Getting account without lock: {}", accountNumber);
        return bankAccountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    /**
     * Example 9: Get balance without lock.
     */
    @Transactional(readOnly = true)
    public BigDecimal getBalance(String accountNumber) {
        BankAccount account = bankAccountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        return account.getBalance();
    }

    /**
     * Helper method for testing: Acquires a pessimistic write lock and holds it for the specified duration.
     * This is useful for testing lock timeout and NO_WAIT scenarios.
     *
     * @param accountNumber The account to lock
     * @param holdDurationMs How long to hold the lock in milliseconds
     */
    @Transactional
    public void holdLockForDuration(String accountNumber, long holdDurationMs) throws InterruptedException {
        log.info("Acquiring and holding lock for account: {} for {} ms", accountNumber, holdDurationMs);

        BankAccount account = bankAccountRepository.findByAccountNumberWithPessimisticWrite(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        // Hold the lock by sleeping within the transaction
        Thread.sleep(holdDurationMs);

        log.info("Releasing lock for account: {}", accountNumber);
    }

    /**
     * Custom exception for insufficient funds.
     */
    public static class InsufficientFundsException extends Exception {
        public InsufficientFundsException(String message) {
            super(message);
        }
    }

    /**
     * Custom exception for lock acquisition failures.
     */
    public static class LockAcquisitionException extends RuntimeException {
        public LockAcquisitionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
