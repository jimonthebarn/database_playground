package de.jotb.databaseplayground.jpa.transactions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Service demonstrating various transaction management scenarios in Spring.
 *
 * Key concepts:
 * - @Transactional annotation
 * - Transaction propagation
 * - Transaction isolation levels
 * - Rollback behavior
 * - Read-only transactions
 */
@Service
public class BankingService {

    private static final Logger log = LoggerFactory.getLogger(BankingService.class);

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public BankingService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    /**
     * Example 1: Basic @Transactional
     * Creates an account within a transaction.
     * If any exception occurs, the transaction is rolled back.
     */
    @Transactional
    public Account createAccount(String accountNumber, String accountHolder, BigDecimal initialBalance, String currency) {
        log.info("Creating account: {}", accountNumber);

        if (accountRepository.existsByAccountNumber(accountNumber)) {
            throw new IllegalArgumentException("Account already exists: " + accountNumber);
        }

        Account account = new Account(accountNumber, accountHolder, initialBalance, currency);
        return accountRepository.save(account);
    }

    /**
     * Example 2: Transaction with explicit rollback
     * Deposits money into an account and records the transaction.
     * Both operations are in the same transaction.
     */
    @Transactional
    public void deposit(String accountNumber, BigDecimal amount, String description) {
        log.info("Depositing {} to account {}", amount, accountNumber);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountNumber));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                null, accountNumber, amount, account.getCurrency(),
                Transaction.TransactionType.DEPOSIT,
                Transaction.TransactionStatus.COMPLETED,
                description
        );
        transactionRepository.save(transaction);
    }

    /**
     * Example 3: Transaction with rollback on checked exception
     * By default, @Transactional only rolls back on RuntimeException.
     * Use rollbackFor to specify checked exceptions.
     */
    @Transactional(rollbackFor = Exception.class)
    public void withdraw(String accountNumber, BigDecimal amount, String description) throws InsufficientFundsException {
        log.info("Withdrawing {} from account {}", amount, accountNumber);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountNumber));

        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds in account: " + accountNumber);
        }

        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                accountNumber, null, amount, account.getCurrency(),
                Transaction.TransactionType.WITHDRAWAL,
                Transaction.TransactionStatus.COMPLETED,
                description
        );
        transactionRepository.save(transaction);
    }

    /**
     * Example 4: Transfer with atomic transaction
     * Both debit and credit must succeed, or both are rolled back.
     */
    @Transactional(rollbackFor = Exception.class)
    public void transfer(String fromAccountNumber, String toAccountNumber, BigDecimal amount, String description)
            throws InsufficientFundsException {
        log.info("Transferring {} from {} to {}", amount, fromAccountNumber, toAccountNumber);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }

        if (fromAccountNumber.equals(toAccountNumber)) {
            throw new IllegalArgumentException("Cannot transfer to same account");
        }

        // Debit from source account
        Account fromAccount = accountRepository.findByAccountNumber(fromAccountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Source account not found: " + fromAccountNumber));

        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds in account: " + fromAccountNumber);
        }

        // Credit to destination account
        Account toAccount = accountRepository.findByAccountNumber(toAccountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Destination account not found: " + toAccountNumber));

        // Perform transfer
        fromAccount.setBalance(fromAccount.getBalance().subtract(amount));
        toAccount.setBalance(toAccount.getBalance().add(amount));

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        // Record transaction
        Transaction transaction = new Transaction(
                fromAccountNumber, toAccountNumber, amount, fromAccount.getCurrency(),
                Transaction.TransactionType.TRANSFER,
                Transaction.TransactionStatus.COMPLETED,
                description
        );
        transactionRepository.save(transaction);
    }

    /**
     * Example 5: Read-only transaction
     * Optimizes for read operations - no dirty checking, no flush.
     */
    @Transactional(readOnly = true)
    public Account getAccount(String accountNumber) {
        log.info("Getting account: {}", accountNumber);
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountNumber));
    }

    /**
     * Example 6: Transaction with REQUIRES_NEW propagation
     * Creates a new transaction, suspending the current one if it exists.
     * Useful for audit logging that should persist even if main transaction fails.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Transaction recordTransactionLog(String fromAccount, String toAccount, BigDecimal amount,
                                           Transaction.TransactionType type, Transaction.TransactionStatus status) {
        log.info("Recording transaction log: {} {} {}", type, amount, status);

        Transaction transaction = new Transaction(
                fromAccount, toAccount, amount, "USD",
                type, status, "Logged transaction"
        );
        return transactionRepository.save(transaction);
    }

    /**
     * Example 7: Transaction with MANDATORY propagation
     * Requires an existing transaction, throws exception if none exists.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void updateAccountBalance(String accountNumber, BigDecimal newBalance) {
        log.info("Updating account balance: {} to {}", accountNumber, newBalance);

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        account.setBalance(newBalance);
        accountRepository.save(account);
    }

    /**
     * Example 8: Transaction with NESTED propagation
     * Creates a nested transaction (savepoint) if a transaction exists.
     */
    @Transactional(propagation = Propagation.NESTED)
    public void updateAccountMetadata(String accountNumber, String newHolder) {
        log.info("Updating account metadata: {}", accountNumber);

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        account.setAccountHolder(newHolder);
        accountRepository.save(account);
    }

    /**
     * Example 9: Transaction with READ_COMMITTED isolation
     * Prevents dirty reads but allows non-repeatable reads.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BigDecimal getAccountBalance(String accountNumber) {
        log.info("Getting balance with READ_COMMITTED isolation: {}", accountNumber);

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        return account.getBalance();
    }

    /**
     * Example 10: Transaction with SERIALIZABLE isolation
     * Highest isolation level - prevents dirty reads, non-repeatable reads, and phantom reads.
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public BigDecimal getTotalBalance() {
        log.info("Getting total balance with SERIALIZABLE isolation");

        return accountRepository.findAll().stream()
                .map(Account::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Example 11: Programmatic rollback
     * Sometimes you need to rollback without throwing an exception.
     */
    @Transactional
    public boolean tryTransfer(String fromAccountNumber, String toAccountNumber, BigDecimal amount) {
        try {
            transfer(fromAccountNumber, toAccountNumber, amount, "Conditional transfer");
            return true;
        } catch (InsufficientFundsException e) {
            log.warn("Transfer failed due to insufficient funds: {}", e.getMessage());
            // Transaction will still rollback because of the exception
            return false;
        }
    }

    /**
     * Example 12: Transaction with timeout
     * Automatically rolls back if transaction takes too long (in seconds).
     */
    @Transactional(timeout = 5)
    public void performLongRunningOperation(String accountNumber) {
        log.info("Performing long-running operation on account: {}", accountNumber);

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        // Simulate long-running operation
        account.setBalance(account.getBalance().add(BigDecimal.ONE));
        accountRepository.save(account);
    }

    /**
     * Example 13: noRollbackFor - prevent rollback on specific exceptions
     * Useful when certain exceptions should not cause rollback.
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void createAccountWithValidation(String accountNumber, String accountHolder, BigDecimal balance) {
        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }

        Account account = new Account(accountNumber, accountHolder, balance, "USD");
        accountRepository.save(account);
    }

    /**
     * Custom exception for business logic
     */
    public static class InsufficientFundsException extends Exception {
        public InsufficientFundsException(String message) {
            super(message);
        }
    }
}
