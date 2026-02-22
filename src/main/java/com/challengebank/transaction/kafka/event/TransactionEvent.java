package com.challengebank.transaction.kafka.event;

import java.time.LocalDateTime;

public class TransactionEvent {

    public String eventId;
    public String eventType;
    public String transactionId;
    public String transactionType;
    public String sourceAccountNumber;
    public String destinationAccountNumber;
    public double amount;
    public double fee;
    public double totalAmount;
    public String currency;
    public String status;
    public String referenceNumber;
    public String initiatedBy;
    public String errorMessage;
    public LocalDateTime timestamp;

    public TransactionEvent() {
    }

    public TransactionEvent(String eventId, String eventType, String transactionId,
                             String transactionType, String sourceAccountNumber,
                             String destinationAccountNumber, double amount, double fee,
                             double totalAmount, String currency, String status,
                             String referenceNumber, String initiatedBy, String errorMessage,
                             LocalDateTime timestamp) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.transactionId = transactionId;
        this.transactionType = transactionType;
        this.sourceAccountNumber = sourceAccountNumber;
        this.destinationAccountNumber = destinationAccountNumber;
        this.amount = amount;
        this.fee = fee;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.status = status;
        this.referenceNumber = referenceNumber;
        this.initiatedBy = initiatedBy;
        this.errorMessage = errorMessage;
        this.timestamp = timestamp;
    }
}
