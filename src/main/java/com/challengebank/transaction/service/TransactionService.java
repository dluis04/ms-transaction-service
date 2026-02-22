package com.challengebank.transaction.service;

import com.challengebank.transaction.exception.InvalidTransactionOperationException;
import com.challengebank.transaction.exception.TransactionNotFoundException;
import com.challengebank.transaction.mapper.TransactionMapper;
import com.challengebank.transaction.model.dto.request.CancelTransactionRequest;
import com.challengebank.transaction.model.dto.request.CreateTransactionRequest;
import com.challengebank.transaction.model.dto.request.ReverseTransactionRequest;
import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransactionStatusResponse;
import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.repository.TransactionRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.logging.Log;
import io.quarkus.panache.common.Page;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@ApplicationScoped
public class TransactionService {

    @Inject
    TransactionRepository transactionRepository;

    @Inject
    TransactionMapper transactionMapper;

    @Inject
    MeterRegistry meterRegistry;

    Counter transferSuccessCounter;
    Counter transferFailureCounter;
    final AtomicReference<Double> totalTransferredAmount = new AtomicReference<>(0.0);

    @PostConstruct
    public void initMetrics() {
        transferSuccessCounter = meterRegistry.counter("transaction.transfer.success");
        transferFailureCounter = meterRegistry.counter("transaction.transfer.failure");
        Gauge.builder("transaction.transfer.total.amount", totalTransferredAmount, AtomicReference::get)
                .description("Total amount transferred")
                .register(meterRegistry);
    }

    public TransactionPageResponse getAllTransactions(int page, int size,
                                                      TransactionStatus status,
                                                      TransactionType type,
                                                      LocalDateTime startDate,
                                                      LocalDateTime endDate) {
        PanacheQuery<Transaction> query;

        if (status != null && type != null && startDate != null && endDate != null) {
            query = transactionRepository.findByStatusAndTypeAndDateRange(status, type, startDate, endDate);
        } else if (status != null && type != null) {
            query = transactionRepository.findByStatusAndType(status, type);
        } else if (status != null && startDate != null && endDate != null) {
            query = transactionRepository.findByStatusAndDateRange(status, startDate, endDate);
        } else if (type != null && startDate != null && endDate != null) {
            query = transactionRepository.findByTypeAndDateRange(type, startDate, endDate);
        } else if (status != null) {
            query = transactionRepository.findByStatus(status);
        } else if (type != null) {
            query = transactionRepository.findByTransactionType(type);
        } else if (startDate != null && endDate != null) {
            query = transactionRepository.findByDateRange(startDate, endDate);
        } else {
            query = transactionRepository.findAll();
        }

        query = query.page(Page.of(page, size));
        List<Transaction> transactions = query.list();
        long total = query.count();
        return transactionMapper.toPageResponse(transactions, page, size, total);
    }

    @Transactional
    public TransactionResponse createTransaction(CreateTransactionRequest request, String initiatedBy) {
        Transaction transaction = new Transaction();
        transaction.transactionType = request.transactionType;
        transaction.sourceAccountNumber = request.sourceAccountNumber;
        transaction.destinationAccountNumber = request.destinationAccountNumber;
        transaction.amount = request.amount;
        transaction.currency = request.currency != null ? request.currency : "USD";
        transaction.fee = 0.0;
        transaction.totalAmount = request.amount;
        transaction.status = TransactionStatus.COMPLETED;
        transaction.description = request.description;
        transaction.referenceNumber = request.referenceNumber;
        transaction.initiatedBy = initiatedBy;
        transaction.metadata = transactionMapper.serializeMetadata(request.metadata);
        transaction.processedAt = LocalDateTime.now();
        transaction.completedAt = LocalDateTime.now();

        transactionRepository.persist(transaction);
        transferSuccessCounter.increment();
        totalTransferredAmount.updateAndGet(v -> v + transaction.amount);
        Log.infof("Created transaction %s of type %s", transaction.transactionId, transaction.transactionType);
        return transactionMapper.toResponse(transaction);
    }

    public TransactionResponse getTransactionById(UUID transactionId) {
        Transaction transaction = transactionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "Transaction not found: " + transactionId));
        return transactionMapper.toResponse(transaction);
    }

    public TransactionStatusResponse getTransactionStatus(UUID transactionId) {
        Transaction transaction = transactionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "Transaction not found: " + transactionId));
        return transactionMapper.toStatusResponse(transaction);
    }

    @Transactional
    public TransactionResponse cancelTransaction(UUID transactionId, CancelTransactionRequest request) {
        Transaction transaction = transactionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "Transaction not found: " + transactionId));

        if (transaction.status != TransactionStatus.PENDING) {
            throw new InvalidTransactionOperationException(
                    "Only PENDING transactions can be cancelled. Current status: " + transaction.status);
        }

        transaction.status = TransactionStatus.CANCELLED;
        transaction.completedAt = LocalDateTime.now();
        if (request != null && request.reason != null) {
            transaction.reversalReason = request.reason;
        }
        transactionRepository.persist(transaction);
        Log.infof("Transaction %s cancelled", transactionId);
        return transactionMapper.toResponse(transaction);
    }

    @Transactional
    public TransactionResponse reverseTransaction(UUID transactionId, ReverseTransactionRequest request,
                                                   String initiatedBy) {
        Transaction original = transactionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "Transaction not found: " + transactionId));

        if (original.status != TransactionStatus.COMPLETED) {
            throw new InvalidTransactionOperationException(
                    "Only COMPLETED transactions can be reversed. Current status: " + original.status);
        }

        original.status = TransactionStatus.REVERSED;
        original.reversalReason = request.reason;
        original.reversalNotes = request.notes;
        original.completedAt = LocalDateTime.now();
        transactionRepository.persist(original);

        Transaction reversal = new Transaction();
        reversal.transactionType = TransactionType.REFUND;
        reversal.sourceAccountNumber = original.destinationAccountNumber;
        reversal.destinationAccountNumber = original.sourceAccountNumber;
        reversal.amount = original.amount;
        reversal.currency = original.currency;
        reversal.fee = 0.0;
        reversal.totalAmount = original.amount;
        reversal.status = TransactionStatus.COMPLETED;
        reversal.description = "Reversal of transaction: " + transactionId + ". Reason: " + request.reason;
        reversal.initiatedBy = initiatedBy;
        reversal.originalTransactionId = transactionId;
        reversal.processedAt = LocalDateTime.now();
        reversal.completedAt = LocalDateTime.now();
        transactionRepository.persist(reversal);

        Log.infof("Transaction %s reversed. Reversal transaction: %s", transactionId, reversal.transactionId);
        return transactionMapper.toResponse(reversal);
    }

    public TransactionPageResponse getHistoryByAccount(String accountNumber, int page, int size,
                                                        LocalDateTime startDate, LocalDateTime endDate,
                                                        TransactionType type) {
        PanacheQuery<Transaction> query;

        if (type != null && startDate != null && endDate != null) {
            query = transactionRepository.findByAccountNumberTypeAndDateRange(accountNumber, type, startDate, endDate);
        } else if (type != null) {
            query = transactionRepository.findByAccountNumberAndType(accountNumber, type);
        } else if (startDate != null && endDate != null) {
            query = transactionRepository.findByAccountNumberAndDateRange(accountNumber, startDate, endDate);
        } else {
            query = transactionRepository.findByAccountNumber(accountNumber);
        }

        query = query.page(Page.of(page, size));
        List<Transaction> transactions = query.list();
        long total = query.count();
        return transactionMapper.toPageResponse(transactions, page, size, total);
    }

    public TransactionPageResponse getHistoryByCustomer(List<String> accountNumbers, int page, int size,
                                                         LocalDateTime startDate, LocalDateTime endDate) {
        if (accountNumbers == null || accountNumbers.isEmpty()) {
            return transactionMapper.toPageResponse(List.of(), page, size, 0L);
        }

        PanacheQuery<Transaction> query;
        if (startDate != null && endDate != null) {
            query = transactionRepository.findByAccountNumbersAndDateRange(accountNumbers, startDate, endDate);
        } else {
            query = transactionRepository.findByAccountNumbers(accountNumbers);
        }

        query = query.page(Page.of(page, size));
        List<Transaction> transactions = query.list();
        long total = query.count();
        return transactionMapper.toPageResponse(transactions, page, size, total);
    }
}
