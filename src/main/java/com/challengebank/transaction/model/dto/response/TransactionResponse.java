package com.challengebank.transaction.model.dto.response;

import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public class TransactionResponse {

    public UUID transactionId;
    public TransactionType transactionType;
    public String sourceAccountNumber;
    public String destinationAccountNumber;
    public double amount;
    public String currency;
    public double fee;
    public double totalAmount;
    public TransactionStatus status;
    public String description;
    public String referenceNumber;
    public String initiatedBy;
    public LocalDateTime createdAt;
    public LocalDateTime processedAt;
    public LocalDateTime completedAt;
    public String errorMessage;
    public Map<String, Object> metadata;
}
