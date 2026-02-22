package com.challengebank.transaction.controller;

import com.challengebank.transaction.client.AccountServiceClient;
import com.challengebank.transaction.client.dto.AccountResponse;
import com.challengebank.transaction.exception.AccountServiceException;
import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.service.TransactionService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HistoryControllerTest {

    @Mock
    TransactionService transactionService;

    @Mock
    AccountServiceClient accountServiceClient;

    @InjectMocks
    HistoryController controller;

    @Test
    void testGetHistoryByAccount_noFilters() {
        String accountNumber = "1234567890";
        TransactionPageResponse expected = new TransactionPageResponse();

        when(transactionService.getHistoryByAccount(eq(accountNumber), anyInt(), anyInt(),
                isNull(), isNull(), isNull())).thenReturn(expected);

        Response response = controller.getHistoryByAccount(accountNumber, 0, 20, null, null, null);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testGetHistoryByAccount_withFilters() {
        String accountNumber = "1234567890";
        TransactionPageResponse expected = new TransactionPageResponse();

        when(transactionService.getHistoryByAccount(anyString(), anyInt(), anyInt(),
                any(), any(), any())).thenReturn(expected);

        Response response = controller.getHistoryByAccount(accountNumber, 0, 20,
                "2024-01-01T00:00:00", "2024-01-31T23:59:59", TransactionType.TRANSFER);

        assertEquals(200, response.getStatus());
    }

    @Test
    void testGetHistoryByCustomer_success() {
        UUID customerId = UUID.randomUUID();
        AccountResponse account = new AccountResponse();
        account.accountNumber = "1234567890";

        TransactionPageResponse expected = new TransactionPageResponse();

        when(accountServiceClient.getAccountsByCustomer(customerId)).thenReturn(List.of(account));
        when(transactionService.getHistoryByCustomer(any(), anyInt(), anyInt(), isNull(), isNull()))
                .thenReturn(expected);

        Response response = controller.getHistoryByCustomer(customerId, 0, 20, null, null);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testGetHistoryByCustomer_withDates() {
        UUID customerId = UUID.randomUUID();
        AccountResponse account = new AccountResponse();
        account.accountNumber = "1234567890";

        TransactionPageResponse expected = new TransactionPageResponse();

        when(accountServiceClient.getAccountsByCustomer(customerId)).thenReturn(List.of(account));
        when(transactionService.getHistoryByCustomer(any(), anyInt(), anyInt(), any(), any()))
                .thenReturn(expected);

        Response response = controller.getHistoryByCustomer(customerId, 0, 20,
                "2024-01-01T00:00:00", "2024-01-31T23:59:59");

        assertEquals(200, response.getStatus());
    }

    @Test
    void testGetHistoryByCustomer_customerNotFound() {
        UUID customerId = UUID.randomUUID();

        when(accountServiceClient.getAccountsByCustomer(customerId))
                .thenThrow(new RuntimeException("Not found"));

        assertThrows(AccountServiceException.class,
                () -> controller.getHistoryByCustomer(customerId, 0, 20, null, null));
    }

    @Test
    void testGetHistoryByCustomer_noAccounts() {
        UUID customerId = UUID.randomUUID();

        when(accountServiceClient.getAccountsByCustomer(customerId)).thenReturn(List.of());

        assertThrows(AccountServiceException.class,
                () -> controller.getHistoryByCustomer(customerId, 0, 20, null, null));
    }

    @Test
    void testGetHistoryByCustomer_nullAccounts() {
        UUID customerId = UUID.randomUUID();

        when(accountServiceClient.getAccountsByCustomer(customerId)).thenReturn(null);

        assertThrows(AccountServiceException.class,
                () -> controller.getHistoryByCustomer(customerId, 0, 20, null, null));
    }
}
