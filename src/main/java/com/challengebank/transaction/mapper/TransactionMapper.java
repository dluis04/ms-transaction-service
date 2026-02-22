package com.challengebank.transaction.mapper;

import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransactionStatusResponse;
import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class TransactionMapper {

    @Inject
    ObjectMapper objectMapper;

    public TransactionResponse toResponse(Transaction transaction) {
        TransactionResponse response = new TransactionResponse();
        response.transactionId = transaction.transactionId;
        response.transactionType = transaction.transactionType;
        response.sourceAccountNumber = transaction.sourceAccountNumber;
        response.destinationAccountNumber = transaction.destinationAccountNumber;
        response.amount = transaction.amount;
        response.currency = transaction.currency;
        response.fee = transaction.fee;
        response.totalAmount = transaction.totalAmount;
        response.status = transaction.status;
        response.description = transaction.description;
        response.referenceNumber = transaction.referenceNumber;
        response.initiatedBy = transaction.initiatedBy;
        response.createdAt = transaction.createdAt;
        response.processedAt = transaction.processedAt;
        response.completedAt = transaction.completedAt;
        response.errorMessage = transaction.errorMessage;
        response.metadata = parseMetadata(transaction.metadata);
        return response;
    }

    public TransactionPageResponse toPageResponse(List<Transaction> transactions,
                                                   int page, int size, long totalElements) {
        TransactionPageResponse response = new TransactionPageResponse();
        response.content = transactions.stream().map(this::toResponse).toList();
        response.page = page;
        response.size = size;
        response.totalElements = totalElements;
        response.totalPages = (int) Math.ceil((double) totalElements / size);
        return response;
    }

    public TransactionStatusResponse toStatusResponse(Transaction transaction) {
        TransactionStatusResponse response = new TransactionStatusResponse();
        response.transactionId = transaction.transactionId;
        response.status = transaction.status;
        response.lastUpdated = transaction.completedAt != null ? transaction.completedAt
                : (transaction.processedAt != null ? transaction.processedAt : transaction.createdAt);
        response.canBeReversed = transaction.status == TransactionStatus.COMPLETED;
        response.canBeCancelled = transaction.status == TransactionStatus.PENDING;
        response.statusHistory = buildStatusHistory(transaction);
        return response;
    }

    public String serializeMetadata(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (Exception e) {
            Log.warnf("Failed to serialize metadata: %s", e.getMessage());
            return null;
        }
    }

    public Map<String, Object> parseMetadata(String metadataJson) {
        if (metadataJson == null || metadataJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(metadataJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            Log.warnf("Failed to parse metadata: %s", e.getMessage());
            return null;
        }
    }

    private List<TransactionStatusResponse.StatusHistoryEntry> buildStatusHistory(Transaction transaction) {
        List<TransactionStatusResponse.StatusHistoryEntry> history = new ArrayList<>();

        if (transaction.createdAt != null) {
            history.add(new TransactionStatusResponse.StatusHistoryEntry(
                    TransactionStatus.PENDING.name(), transaction.createdAt, "system"));
        }
        if (transaction.processedAt != null) {
            history.add(new TransactionStatusResponse.StatusHistoryEntry(
                    TransactionStatus.PROCESSING.name(), transaction.processedAt, "system"));
        }
        if (transaction.completedAt != null) {
            history.add(new TransactionStatusResponse.StatusHistoryEntry(
                    transaction.status.name(), transaction.completedAt, "system"));
        }
        return history;
    }
}
