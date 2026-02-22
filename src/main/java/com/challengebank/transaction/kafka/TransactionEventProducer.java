package com.challengebank.transaction.kafka;

import com.challengebank.transaction.kafka.event.TransactionEvent;
import com.challengebank.transaction.model.entity.Transaction;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

import java.time.LocalDateTime;
import java.util.UUID;

@ApplicationScoped
public class TransactionEventProducer {

    @Inject
    @Channel("transactions-completed")
    Emitter<String> completedEmitter;

    @Inject
    @Channel("transactions-failed")
    Emitter<String> failedEmitter;

    @Inject
    ObjectMapper objectMapper;

    public void publishCompleted(Transaction transaction) {
        try {
            TransactionEvent event = buildEvent(transaction, "TRANSACTION_COMPLETED");
            String json = objectMapper.writeValueAsString(event);
            completedEmitter.send(json);
            Log.infof("Published TRANSACTION_COMPLETED event for transaction: %s", transaction.transactionId);
        } catch (Exception e) {
            Log.errorf("Failed to publish COMPLETED event for transaction %s: %s",
                    transaction.transactionId, e.getMessage());
        }
    }

    public void publishFailed(Transaction transaction) {
        try {
            TransactionEvent event = buildEvent(transaction, "TRANSACTION_FAILED");
            String json = objectMapper.writeValueAsString(event);
            failedEmitter.send(json);
            Log.infof("Published TRANSACTION_FAILED event for transaction: %s", transaction.transactionId);
        } catch (Exception e) {
            Log.errorf("Failed to publish FAILED event for transaction %s: %s",
                    transaction.transactionId, e.getMessage());
        }
    }

    private TransactionEvent buildEvent(Transaction transaction, String eventType) {
        return new TransactionEvent(
                UUID.randomUUID().toString(),
                eventType,
                transaction.transactionId != null ? transaction.transactionId.toString() : null,
                transaction.transactionType != null ? transaction.transactionType.name() : null,
                transaction.sourceAccountNumber,
                transaction.destinationAccountNumber,
                transaction.amount,
                transaction.fee,
                transaction.totalAmount,
                transaction.currency,
                transaction.status != null ? transaction.status.name() : null,
                transaction.referenceNumber,
                transaction.initiatedBy,
                transaction.errorMessage,
                LocalDateTime.now()
        );
    }
}
