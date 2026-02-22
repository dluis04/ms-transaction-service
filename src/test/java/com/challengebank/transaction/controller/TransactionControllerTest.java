package com.challengebank.transaction.controller;

import com.challengebank.transaction.model.dto.request.CancelTransactionRequest;
import com.challengebank.transaction.model.dto.request.CreateTransactionRequest;
import com.challengebank.transaction.model.dto.request.ReverseTransactionRequest;
import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransactionStatusResponse;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.service.TransactionService;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {

    @Mock
    TransactionService transactionService;

    @Mock
    JsonWebToken jwt;

    @InjectMocks
    TransactionController controller;

    @BeforeEach
    void setUp() {
        lenient().when(jwt.getSubject()).thenReturn("user@bank.com");
    }

    @Test
    void testGetAllTransactions_noFilters() {
        TransactionPageResponse expected = new TransactionPageResponse();
        expected.content = List.of();
        expected.totalElements = 0;

        when(transactionService.getAllTransactions(0, 20, null, null, null, null))
                .thenReturn(expected);

        Response response = controller.getAllTransactions(0, 20, null, null, null, null);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testGetAllTransactions_withFilters() {
        TransactionPageResponse expected = new TransactionPageResponse();
        when(transactionService.getAllTransactions(anyInt(), anyInt(), any(), any(), any(), any()))
                .thenReturn(expected);

        Response response = controller.getAllTransactions(0, 10, TransactionStatus.COMPLETED,
                TransactionType.TRANSFER, "2024-01-01T00:00:00", "2024-01-31T23:59:59");

        assertEquals(200, response.getStatus());
    }

    @Test
    void testGetAllTransactions_noDateFilters() {
        TransactionPageResponse expected = new TransactionPageResponse();
        when(transactionService.getAllTransactions(0, 20, null, null, null, null))
                .thenReturn(expected);

        Response response = controller.getAllTransactions(0, 20, null, null, null, null);

        assertEquals(200, response.getStatus());
    }

    @Test
    void testCreateTransaction() {
        CreateTransactionRequest request = new CreateTransactionRequest();
        request.transactionType = TransactionType.DEPOSIT;
        request.amount = 500.0;

        TransactionResponse expected = new TransactionResponse();
        when(transactionService.createTransaction(eq(request), eq("user@bank.com")))
                .thenReturn(expected);

        Response response = controller.createTransaction(request);

        assertEquals(201, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testGetTransactionById() {
        UUID id = UUID.randomUUID();
        TransactionResponse expected = new TransactionResponse();

        when(transactionService.getTransactionById(id)).thenReturn(expected);

        Response response = controller.getTransactionById(id);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testGetTransactionStatus() {
        UUID id = UUID.randomUUID();
        TransactionStatusResponse expected = new TransactionStatusResponse();

        when(transactionService.getTransactionStatus(id)).thenReturn(expected);

        Response response = controller.getTransactionStatus(id);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testCancelTransaction() {
        UUID id = UUID.randomUUID();
        CancelTransactionRequest request = new CancelTransactionRequest();
        TransactionResponse expected = new TransactionResponse();

        when(transactionService.cancelTransaction(id, request)).thenReturn(expected);

        Response response = controller.cancelTransaction(id, request);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testReverseTransaction() {
        UUID id = UUID.randomUUID();
        ReverseTransactionRequest request = new ReverseTransactionRequest();
        request.reason = "Customer request";

        TransactionResponse expected = new TransactionResponse();
        when(transactionService.reverseTransaction(eq(id), eq(request), eq("user@bank.com")))
                .thenReturn(expected);

        Response response = controller.reverseTransaction(id, request);

        assertEquals(201, response.getStatus());
        assertSame(expected, response.getEntity());
    }
}
