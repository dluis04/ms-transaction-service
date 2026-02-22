package com.challengebank.transaction.model.dto.response;

import com.challengebank.transaction.model.enums.TransactionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class TransactionStatusResponse {

    public UUID transactionId;
    public TransactionStatus status;
    public List<StatusHistoryEntry> statusHistory;
    public LocalDateTime lastUpdated;
    public boolean canBeReversed;
    public boolean canBeCancelled;

    public static class StatusHistoryEntry {
        public String status;
        public LocalDateTime timestamp;
        public String changedBy;

        public StatusHistoryEntry(String status, LocalDateTime timestamp, String changedBy) {
            this.status = status;
            this.timestamp = timestamp;
            this.changedBy = changedBy;
        }
    }
}
