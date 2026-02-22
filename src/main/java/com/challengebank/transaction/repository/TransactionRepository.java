package com.challengebank.transaction.repository;

import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class TransactionRepository implements PanacheRepositoryBase<Transaction, UUID> {

    public Optional<Transaction> findByTransactionId(UUID transactionId) {
        return findByIdOptional(transactionId);
    }

    public PanacheQuery<Transaction> findByStatus(TransactionStatus status) {
        return find("status", Sort.by("createdAt").descending(), status);
    }

    public PanacheQuery<Transaction> findByTransactionType(TransactionType type) {
        return find("transactionType", Sort.by("createdAt").descending(), type);
    }

    public PanacheQuery<Transaction> findByStatusAndType(TransactionStatus status, TransactionType type) {
        return find("status = ?1 and transactionType = ?2 order by createdAt desc", status, type);
    }

    public PanacheQuery<Transaction> findByDateRange(LocalDateTime start, LocalDateTime end) {
        return find("createdAt >= ?1 and createdAt <= ?2 order by createdAt desc", start, end);
    }

    public PanacheQuery<Transaction> findByStatusAndDateRange(TransactionStatus status,
                                                               LocalDateTime start, LocalDateTime end) {
        return find("status = ?1 and createdAt >= ?2 and createdAt <= ?3 order by createdAt desc",
                status, start, end);
    }

    public PanacheQuery<Transaction> findByTypeAndDateRange(TransactionType type,
                                                             LocalDateTime start, LocalDateTime end) {
        return find("transactionType = ?1 and createdAt >= ?2 and createdAt <= ?3 order by createdAt desc",
                type, start, end);
    }

    public PanacheQuery<Transaction> findByStatusAndTypeAndDateRange(TransactionStatus status,
                                                                      TransactionType type,
                                                                      LocalDateTime start,
                                                                      LocalDateTime end) {
        return find("status = ?1 and transactionType = ?2 and createdAt >= ?3 and createdAt <= ?4 order by createdAt desc",
                status, type, start, end);
    }

    public PanacheQuery<Transaction> findByAccountNumber(String accountNumber) {
        return find("sourceAccountNumber = ?1 or destinationAccountNumber = ?1 order by createdAt desc",
                accountNumber);
    }

    public PanacheQuery<Transaction> findByAccountNumberAndDateRange(String accountNumber,
                                                                      LocalDateTime start,
                                                                      LocalDateTime end) {
        return find("(sourceAccountNumber = ?1 or destinationAccountNumber = ?1) and createdAt >= ?2 and createdAt <= ?3 order by createdAt desc",
                accountNumber, start, end);
    }

    public PanacheQuery<Transaction> findByAccountNumberAndType(String accountNumber, TransactionType type) {
        return find("(sourceAccountNumber = ?1 or destinationAccountNumber = ?1) and transactionType = ?2 order by createdAt desc",
                accountNumber, type);
    }

    public PanacheQuery<Transaction> findByAccountNumberTypeAndDateRange(String accountNumber,
                                                                          TransactionType type,
                                                                          LocalDateTime start,
                                                                          LocalDateTime end) {
        return find("(sourceAccountNumber = ?1 or destinationAccountNumber = ?1) and transactionType = ?2 and createdAt >= ?3 and createdAt <= ?4 order by createdAt desc",
                accountNumber, type, start, end);
    }

    public PanacheQuery<Transaction> findByAccountNumbers(List<String> accountNumbers) {
        return find("sourceAccountNumber in ?1 or destinationAccountNumber in ?1 order by createdAt desc",
                accountNumbers);
    }

    public PanacheQuery<Transaction> findByAccountNumbersAndDateRange(List<String> accountNumbers,
                                                                       LocalDateTime start,
                                                                       LocalDateTime end) {
        return find("(sourceAccountNumber in ?1 or destinationAccountNumber in ?1) and createdAt >= ?2 and createdAt <= ?3 order by createdAt desc",
                accountNumbers, start, end);
    }

    public List<Transaction> findByDateRangeList(LocalDateTime start, LocalDateTime end) {
        return list("createdAt >= ?1 and createdAt <= ?2", start, end);
    }

    public List<Transaction> findByAccountNumberAndDateRangeList(String accountNumber,
                                                                   LocalDateTime start,
                                                                   LocalDateTime end) {
        return list("(sourceAccountNumber = ?1 or destinationAccountNumber = ?1) and createdAt >= ?2 and createdAt <= ?3",
                accountNumber, start, end);
    }

    public long countByStatus(TransactionStatus status) {
        return count("status", status);
    }
}
