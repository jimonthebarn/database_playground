package de.jotb.databaseplayground.jpa.transactions;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByFromAccountNumber(String fromAccountNumber);

    List<Transaction> findByToAccountNumber(String toAccountNumber);

    List<Transaction> findByStatus(Transaction.TransactionStatus status);
}
