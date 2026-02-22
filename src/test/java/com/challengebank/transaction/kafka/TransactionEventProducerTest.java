package com.challengebank.transaction.kafka;

import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionEventProducerTest {

    @Mock
    Emitter<String> completedEmitter;

    @Mock
    Emitter<String> failedEmitter;

    @InjectMocks
    TransactionEventProducer producer;

    @BeforeEach
    void setUp() {
        producer.completedEmitter = completedEmitter;
        producer.failedEmitter = failedEmitter;
        producer.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Test
    void testPublishCompleted_success() {
        Transaction transaction = createTransaction();

        producer.publishCompleted(transaction);

        verify(completedEmitter).send(anyString());
        verify(failedEmitter, never()).send(anyString());
    }

    @Test
    void testPublishFailed_success() {
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.FAILED;
        transaction.errorMessage = "Insufficient funds";

        producer.publishFailed(transaction);

        verify(failedEmitter).send(anyString());
        verify(completedEmitter, never()).send(anyString());
    }

    @Test
    void testPublishCompleted_nullTransactionId() {
        Transaction transaction = createTransaction();
        transaction.transactionId = null;

        producer.publishCompleted(transaction);

        verify(completedEmitter).send(anyString());
    }

    @Test
    void testPublishCompleted_nullTransactionType() {
        Transaction transaction = createTransaction();
        transaction.transactionType = null;

        producer.publishCompleted(transaction);

        verify(completedEmitter).send(anyString());
    }

    @Test
    void testPublishCompleted_emitterThrows() {
        Transaction transaction = createTransaction();
        doThrow(new RuntimeException("Kafka error")).when(completedEmitter).send(anyString());

        // Should not throw - just log the error
        assertDoesNotThrow(() -> producer.publishCompleted(transaction));
    }

    @Test
    void testPublishFailed_emitterThrows() {
        Transaction transaction = createTransaction();
        doThrow(new RuntimeException("Kafka error")).when(failedEmitter).send(anyString());

        // Should not throw - just log the error
        assertDoesNotThrow(() -> producer.publishFailed(transaction));
    }

    private Transaction createTransaction() {
        Transaction transaction = new Transaction();
        transaction.transactionId = UUID.randomUUID();
        transaction.transactionType = TransactionType.TRANSFER;
        transaction.sourceAccountNumber = "1111111111111111";
        transaction.destinationAccountNumber = "2222222222222222";
        transaction.amount = 1000.0;
        transaction.fee = 2.5;
        transaction.totalAmount = 1002.5;
        transaction.currency = "USD";
        transaction.status = TransactionStatus.COMPLETED;
        transaction.referenceNumber = "REF-001";
        transaction.initiatedBy = "user@bank.com";
        transaction.createdAt = LocalDateTime.now();
        return transaction;
    }

    private void assertDoesNotThrow(org.junit.jupiter.api.function.Executable executable) {
        try {
            executable.execute();
        } catch (Throwable t) {
            org.junit.jupiter.api.Assertions.fail("Expected no exception but got: " + t.getMessage());
        }
    }
}
