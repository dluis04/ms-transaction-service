package com.challengebank.transaction.mapper;

import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransactionStatusResponse;
import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionMapperTest {

    TransactionMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new TransactionMapper();
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        mapper.objectMapper = objectMapper;
    }

    @Test
    void testToResponse_fullTransaction() {
        Transaction transaction = createTransaction();

        TransactionResponse response = mapper.toResponse(transaction);

        assertEquals(transaction.transactionId, response.transactionId);
        assertEquals(transaction.transactionType, response.transactionType);
        assertEquals(transaction.sourceAccountNumber, response.sourceAccountNumber);
        assertEquals(transaction.destinationAccountNumber, response.destinationAccountNumber);
        assertEquals(transaction.amount, response.amount);
        assertEquals(transaction.currency, response.currency);
        assertEquals(transaction.fee, response.fee);
        assertEquals(transaction.totalAmount, response.totalAmount);
        assertEquals(transaction.status, response.status);
        assertEquals(transaction.description, response.description);
        assertEquals(transaction.referenceNumber, response.referenceNumber);
        assertEquals(transaction.initiatedBy, response.initiatedBy);
        assertEquals(transaction.createdAt, response.createdAt);
        assertEquals(transaction.processedAt, response.processedAt);
        assertEquals(transaction.completedAt, response.completedAt);
        assertEquals(transaction.errorMessage, response.errorMessage);
    }

    @Test
    void testToResponse_withMetadata() {
        Transaction transaction = createTransaction();
        transaction.metadata = "{\"channel\":\"web\",\"device\":\"mobile\"}";

        TransactionResponse response = mapper.toResponse(transaction);

        assertNotNull(response.metadata);
        assertEquals("web", response.metadata.get("channel"));
    }

    @Test
    void testToResponse_nullMetadata() {
        Transaction transaction = createTransaction();
        transaction.metadata = null;

        TransactionResponse response = mapper.toResponse(transaction);

        assertNull(response.metadata);
    }

    @Test
    void testToPageResponse() {
        Transaction t1 = createTransaction();
        Transaction t2 = createTransaction();

        TransactionPageResponse response = mapper.toPageResponse(List.of(t1, t2), 0, 20, 50L);

        assertEquals(2, response.content.size());
        assertEquals(0, response.page);
        assertEquals(20, response.size);
        assertEquals(50L, response.totalElements);
        assertEquals(3, response.totalPages); // ceil(50/20) = 3
    }

    @Test
    void testToPageResponse_singlePage() {
        TransactionPageResponse response = mapper.toPageResponse(List.of(), 0, 20, 5L);

        assertEquals(0, response.content.size());
        assertEquals(1, response.totalPages); // ceil(5/20) = 1
    }

    @Test
    void testToStatusResponse_pending() {
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.PENDING;
        transaction.processedAt = null;
        transaction.completedAt = null;

        TransactionStatusResponse response = mapper.toStatusResponse(transaction);

        assertEquals(transaction.transactionId, response.transactionId);
        assertEquals(TransactionStatus.PENDING, response.status);
        assertFalse(response.canBeReversed);
        assertTrue(response.canBeCancelled);
        assertEquals(transaction.createdAt, response.lastUpdated);
    }

    @Test
    void testToStatusResponse_processing() {
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.PROCESSING;
        transaction.processedAt = LocalDateTime.now();
        transaction.completedAt = null;

        TransactionStatusResponse response = mapper.toStatusResponse(transaction);

        assertFalse(response.canBeReversed);
        assertFalse(response.canBeCancelled);
        assertEquals(transaction.processedAt, response.lastUpdated);
    }

    @Test
    void testToStatusResponse_completed() {
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.COMPLETED;
        transaction.processedAt = LocalDateTime.now().minusSeconds(5);
        transaction.completedAt = LocalDateTime.now();

        TransactionStatusResponse response = mapper.toStatusResponse(transaction);

        assertTrue(response.canBeReversed);
        assertFalse(response.canBeCancelled);
        assertEquals(transaction.completedAt, response.lastUpdated);
        assertEquals(3, response.statusHistory.size()); // PENDING, PROCESSING, COMPLETED
    }

    @Test
    void testSerializeMetadata_success() {
        Map<String, Object> metadata = Map.of("channel", "web", "device", "mobile");

        String result = mapper.serializeMetadata(metadata);

        assertNotNull(result);
        assertTrue(result.contains("channel"));
        assertTrue(result.contains("web"));
    }

    @Test
    void testSerializeMetadata_null() {
        assertNull(mapper.serializeMetadata(null));
    }

    @Test
    void testSerializeMetadata_empty() {
        assertNull(mapper.serializeMetadata(Map.of()));
    }

    @Test
    void testParseMetadata_success() {
        String json = "{\"channel\":\"web\",\"ip\":\"127.0.0.1\"}";

        Map<String, Object> result = mapper.parseMetadata(json);

        assertNotNull(result);
        assertEquals("web", result.get("channel"));
    }

    @Test
    void testParseMetadata_null() {
        assertNull(mapper.parseMetadata(null));
    }

    @Test
    void testParseMetadata_blank() {
        assertNull(mapper.parseMetadata("  "));
    }

    @Test
    void testParseMetadata_invalidJson() {
        assertNull(mapper.parseMetadata("not-valid-json"));
    }

    private Transaction createTransaction() {
        Transaction transaction = new Transaction();
        transaction.transactionId = UUID.randomUUID();
        transaction.transactionType = TransactionType.TRANSFER;
        transaction.sourceAccountNumber = "1111111111111111";
        transaction.destinationAccountNumber = "2222222222222222";
        transaction.amount = 1000.0;
        transaction.currency = "USD";
        transaction.fee = 2.5;
        transaction.totalAmount = 1002.5;
        transaction.status = TransactionStatus.COMPLETED;
        transaction.description = "Test transfer";
        transaction.referenceNumber = "REF-001";
        transaction.initiatedBy = "user@bank.com";
        transaction.errorMessage = null;
        transaction.createdAt = LocalDateTime.now().minusMinutes(5);
        transaction.processedAt = LocalDateTime.now().minusMinutes(3);
        transaction.completedAt = LocalDateTime.now();
        return transaction;
    }
}
