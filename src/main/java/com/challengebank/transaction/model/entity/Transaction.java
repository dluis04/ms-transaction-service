package com.challengebank.transaction.model.entity;

import com.challengebank.transaction.model.enums.DepositMethod;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.model.enums.WithdrawalMethod;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class Transaction extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "transaction_id", updatable = false, nullable = false)
    public UUID transactionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 15)
    public TransactionType transactionType;

    @Column(name = "source_account_number", length = 20)
    public String sourceAccountNumber;

    @Column(name = "destination_account_number", length = 20)
    public String destinationAccountNumber;

    @Column(name = "amount", nullable = false)
    public double amount;

    @Column(name = "currency", nullable = false, length = 3)
    public String currency;

    @Column(name = "fee", nullable = false)
    public double fee;

    @Column(name = "total_amount", nullable = false)
    public double totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 15)
    public TransactionStatus status;

    @Column(name = "description", length = 500)
    public String description;

    @Column(name = "reference_number", length = 100)
    public String referenceNumber;

    @Column(name = "initiated_by", length = 255)
    public String initiatedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "deposit_method", length = 20)
    public DepositMethod depositMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "withdrawal_method", length = 20)
    public WithdrawalMethod withdrawalMethod;

    @Column(name = "reversal_reason", length = 500)
    public String reversalReason;

    @Column(name = "reversal_notes", length = 1000)
    public String reversalNotes;

    @Column(name = "error_message", length = 500)
    public String errorMessage;

    @Column(name = "original_transaction_id")
    public UUID originalTransactionId;

    @Column(name = "metadata", columnDefinition = "TEXT")
    public String metadata;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    public LocalDateTime createdAt;

    @Column(name = "processed_at")
    public LocalDateTime processedAt;

    @Column(name = "completed_at")
    public LocalDateTime completedAt;
}
