package com.challengebank.transaction.service;

import com.challengebank.transaction.exception.InvalidTransactionOperationException;
import com.challengebank.transaction.exception.TransactionNotFoundException;
import com.challengebank.transaction.mapper.TransactionMapper;
import com.challengebank.transaction.model.dto.request.CancelTransactionRequest;
import com.challengebank.transaction.model.dto.request.CreateTransactionRequest;
import com.challengebank.transaction.model.dto.request.ReverseTransactionRequest;
import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransactionStatusResponse;
import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.repository.TransactionRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    TransactionRepository transactionRepository;

    @Mock
    TransactionMapper transactionMapper;

    @Mock
    MeterRegistry meterRegistry;

    @Mock
    Counter transferSuccessCounter;

    @Mock
    Counter transferFailureCounter;

    @Mock
    Gauge.Builder gaugeBuilder;

    @InjectMocks
    TransactionService transactionService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        when(meterRegistry.counter("transaction.transfer.success")).thenReturn(transferSuccessCounter);
        when(meterRegistry.counter("transaction.transfer.failure")).thenReturn(transferFailureCounter);
        Gauge.Builder<Object> builder = mock(Gauge.Builder.class);
        when(builder.description(anyString())).thenReturn(builder);
        when(builder.register(any())).thenReturn(mock(Gauge.class));
        try (MockedStatic<Gauge> gaugeMock = mockStatic(Gauge.class)) {
            gaugeMock.when(() -> Gauge.builder(anyString(), any(), any())).thenReturn(builder);
            transactionService.initMetrics();
        }
    }

    @Test
    void testGetAllTransactions_noFilter() {
        PanacheQuery<Transaction> query = mockPanacheQuery();
        Transaction tx = createTransaction();
        when(transactionRepository.findAll()).thenReturn(query);
        when(query.list()).thenReturn(List.of(tx));
        when(query.count()).thenReturn(1L);
        TransactionPageResponse expected = new TransactionPageResponse();
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong())).thenReturn(expected);

        TransactionPageResponse result = transactionService.getAllTransactions(0, 20, null, null, null, null);

        assertSame(expected, result);
        verify(transactionRepository).findAll();
    }

    @Test
    void testGetAllTransactions_withStatusFilter() {
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByStatus(TransactionStatus.COMPLETED)).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getAllTransactions(0, 20, TransactionStatus.COMPLETED, null, null, null);

        verify(transactionRepository).findByStatus(TransactionStatus.COMPLETED);
    }

    @Test
    void testGetAllTransactions_withTypeFilter() {
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByTransactionType(TransactionType.TRANSFER)).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getAllTransactions(0, 20, null, TransactionType.TRANSFER, null, null);

        verify(transactionRepository).findByTransactionType(TransactionType.TRANSFER);
    }

    @Test
    void testGetAllTransactions_withStatusAndTypeFilter() {
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByStatusAndType(TransactionStatus.COMPLETED, TransactionType.DEPOSIT))
                .thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getAllTransactions(0, 20, TransactionStatus.COMPLETED, TransactionType.DEPOSIT, null, null);

        verify(transactionRepository).findByStatusAndType(TransactionStatus.COMPLETED, TransactionType.DEPOSIT);
    }

    @Test
    void testGetAllTransactions_withDateRangeFilter() {
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByDateRange(start, end)).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getAllTransactions(0, 20, null, null, start, end);

        verify(transactionRepository).findByDateRange(start, end);
    }

    @Test
    void testGetAllTransactions_withStatusAndDateRangeFilter() {
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByStatusAndDateRange(TransactionStatus.FAILED, start, end))
                .thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getAllTransactions(0, 20, TransactionStatus.FAILED, null, start, end);

        verify(transactionRepository).findByStatusAndDateRange(TransactionStatus.FAILED, start, end);
    }

    @Test
    void testGetAllTransactions_withTypeAndDateRangeFilter() {
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByTypeAndDateRange(TransactionType.WITHDRAWAL, start, end))
                .thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getAllTransactions(0, 20, null, TransactionType.WITHDRAWAL, start, end);

        verify(transactionRepository).findByTypeAndDateRange(TransactionType.WITHDRAWAL, start, end);
    }

    @Test
    void testGetAllTransactions_withAllFilters() {
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByStatusAndTypeAndDateRange(
                TransactionStatus.COMPLETED, TransactionType.TRANSFER, start, end)).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getAllTransactions(0, 20, TransactionStatus.COMPLETED, TransactionType.TRANSFER, start, end);

        verify(transactionRepository).findByStatusAndTypeAndDateRange(
                TransactionStatus.COMPLETED, TransactionType.TRANSFER, start, end);
    }

    @Test
    void testCreateTransaction_success() {
        CreateTransactionRequest request = new CreateTransactionRequest();
        request.transactionType = TransactionType.DEPOSIT;
        request.destinationAccountNumber = "1234567890";
        request.amount = 500.0;
        request.currency = "USD";

        TransactionResponse expected = new TransactionResponse();
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(expected);

        TransactionResponse result = transactionService.createTransaction(request, "user@bank.com");

        assertSame(expected, result);
        verify(transactionRepository).persist(any(Transaction.class));
        verify(transferSuccessCounter).increment();
    }

    @Test
    void testCreateTransaction_defaultCurrency() {
        CreateTransactionRequest request = new CreateTransactionRequest();
        request.transactionType = TransactionType.DEPOSIT;
        request.amount = 100.0;
        request.currency = null;

        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        transactionService.createTransaction(request, "user@bank.com");

        verify(transactionRepository).persist(argThat((Transaction t) -> "USD".equals(t.currency)));
    }

    @Test
    void testGetTransactionById_found() {
        UUID id = UUID.randomUUID();
        Transaction transaction = createTransaction();
        transaction.transactionId = id;
        TransactionResponse expected = new TransactionResponse();

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.of(transaction));
        when(transactionMapper.toResponse(transaction)).thenReturn(expected);

        TransactionResponse result = transactionService.getTransactionById(id);

        assertSame(expected, result);
    }

    @Test
    void testGetTransactionById_notFound() {
        UUID id = UUID.randomUUID();
        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class,
                () -> transactionService.getTransactionById(id));
    }

    @Test
    void testGetTransactionStatus_found() {
        UUID id = UUID.randomUUID();
        Transaction transaction = createTransaction();
        TransactionStatusResponse expected = new TransactionStatusResponse();

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.of(transaction));
        when(transactionMapper.toStatusResponse(transaction)).thenReturn(expected);

        TransactionStatusResponse result = transactionService.getTransactionStatus(id);

        assertSame(expected, result);
    }

    @Test
    void testGetTransactionStatus_notFound() {
        UUID id = UUID.randomUUID();
        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class,
                () -> transactionService.getTransactionStatus(id));
    }

    @Test
    void testCancelTransaction_success() {
        UUID id = UUID.randomUUID();
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.PENDING;
        CancelTransactionRequest request = new CancelTransactionRequest();
        request.reason = "Test cancellation";

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.of(transaction));
        when(transactionMapper.toResponse(transaction)).thenReturn(new TransactionResponse());

        transactionService.cancelTransaction(id, request);

        assertEquals(TransactionStatus.CANCELLED, transaction.status);
        assertEquals("Test cancellation", transaction.reversalReason);
        verify(transactionRepository).persist(transaction);
    }

    @Test
    void testCancelTransaction_nullRequest() {
        UUID id = UUID.randomUUID();
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.PENDING;

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.of(transaction));
        when(transactionMapper.toResponse(transaction)).thenReturn(new TransactionResponse());

        transactionService.cancelTransaction(id, null);

        assertEquals(TransactionStatus.CANCELLED, transaction.status);
    }

    @Test
    void testCancelTransaction_notPending() {
        UUID id = UUID.randomUUID();
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.COMPLETED;

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.of(transaction));

        assertThrows(InvalidTransactionOperationException.class,
                () -> transactionService.cancelTransaction(id, null));
    }

    @Test
    void testCancelTransaction_notFound() {
        UUID id = UUID.randomUUID();
        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class,
                () -> transactionService.cancelTransaction(id, null));
    }

    @Test
    void testReverseTransaction_success() {
        UUID id = UUID.randomUUID();
        Transaction transaction = createTransaction();
        transaction.transactionId = id;
        transaction.status = TransactionStatus.COMPLETED;
        transaction.amount = 500.0;
        transaction.currency = "USD";

        ReverseTransactionRequest request = new ReverseTransactionRequest();
        request.reason = "Customer request";
        request.notes = "Approved by manager";

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.of(transaction));
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        transactionService.reverseTransaction(id, request, "admin@bank.com");

        assertEquals(TransactionStatus.REVERSED, transaction.status);
        verify(transactionRepository, times(2)).persist(any(Transaction.class));
    }

    @Test
    void testReverseTransaction_notCompleted() {
        UUID id = UUID.randomUUID();
        Transaction transaction = createTransaction();
        transaction.status = TransactionStatus.FAILED;

        ReverseTransactionRequest request = new ReverseTransactionRequest();
        request.reason = "Test";

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.of(transaction));

        assertThrows(InvalidTransactionOperationException.class,
                () -> transactionService.reverseTransaction(id, request, "admin"));
    }

    @Test
    void testReverseTransaction_notFound() {
        UUID id = UUID.randomUUID();
        ReverseTransactionRequest request = new ReverseTransactionRequest();
        request.reason = "Test";

        when(transactionRepository.findByTransactionId(id)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class,
                () -> transactionService.reverseTransaction(id, request, "admin"));
    }

    @Test
    void testGetHistoryByAccount_noFilter() {
        String accountNumber = "1234567890";
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByAccountNumber(accountNumber)).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getHistoryByAccount(accountNumber, 0, 20, null, null, null);

        verify(transactionRepository).findByAccountNumber(accountNumber);
    }

    @Test
    void testGetHistoryByAccount_withTypeFilter() {
        String accountNumber = "1234567890";
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByAccountNumberAndType(accountNumber, TransactionType.DEPOSIT))
                .thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getHistoryByAccount(accountNumber, 0, 20, null, null, TransactionType.DEPOSIT);

        verify(transactionRepository).findByAccountNumberAndType(accountNumber, TransactionType.DEPOSIT);
    }

    @Test
    void testGetHistoryByAccount_withDateRange() {
        String accountNumber = "1234567890";
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByAccountNumberAndDateRange(accountNumber, start, end))
                .thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getHistoryByAccount(accountNumber, 0, 20, start, end, null);

        verify(transactionRepository).findByAccountNumberAndDateRange(accountNumber, start, end);
    }

    @Test
    void testGetHistoryByAccount_withAllFilters() {
        String accountNumber = "1234567890";
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByAccountNumberTypeAndDateRange(
                accountNumber, TransactionType.TRANSFER, start, end)).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getHistoryByAccount(accountNumber, 0, 20, start, end, TransactionType.TRANSFER);

        verify(transactionRepository).findByAccountNumberTypeAndDateRange(
                accountNumber, TransactionType.TRANSFER, start, end);
    }

    @Test
    void testGetHistoryByCustomer_emptyAccounts() {
        TransactionPageResponse empty = new TransactionPageResponse();
        empty.content = List.of();
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong())).thenReturn(empty);

        TransactionPageResponse result = transactionService.getHistoryByCustomer(
                List.of(), 0, 20, null, null);

        assertEquals(0, result.totalElements);
        assertEquals(0, result.content.size());
    }

    @Test
    void testGetHistoryByCustomer_nullAccounts() {
        TransactionPageResponse empty = new TransactionPageResponse();
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong())).thenReturn(empty);

        TransactionPageResponse result = transactionService.getHistoryByCustomer(
                null, 0, 20, null, null);

        assertEquals(0, result.totalElements);
    }

    @Test
    void testGetHistoryByCustomer_withAccounts() {
        List<String> accountNumbers = List.of("1111111111", "2222222222");
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByAccountNumbers(accountNumbers)).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getHistoryByCustomer(accountNumbers, 0, 20, null, null);

        verify(transactionRepository).findByAccountNumbers(accountNumbers);
    }

    @Test
    void testGetHistoryByCustomer_withDateRange() {
        List<String> accountNumbers = List.of("1111111111");
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        PanacheQuery<Transaction> query = mockPanacheQuery();
        when(transactionRepository.findByAccountNumbersAndDateRange(accountNumbers, start, end))
                .thenReturn(query);
        when(query.list()).thenReturn(List.of());
        when(query.count()).thenReturn(0L);
        when(transactionMapper.toPageResponse(any(), anyInt(), anyInt(), anyLong()))
                .thenReturn(new TransactionPageResponse());

        transactionService.getHistoryByCustomer(accountNumbers, 0, 20, start, end);

        verify(transactionRepository).findByAccountNumbersAndDateRange(accountNumbers, start, end);
    }

    @SuppressWarnings("unchecked")
    private PanacheQuery<Transaction> mockPanacheQuery() {
        PanacheQuery<Transaction> query = mock(PanacheQuery.class);
        when(query.page(any(Page.class))).thenReturn(query);
        return query;
    }

    private Transaction createTransaction() {
        Transaction transaction = new Transaction();
        transaction.transactionId = UUID.randomUUID();
        transaction.transactionType = TransactionType.TRANSFER;
        transaction.amount = 100.0;
        transaction.fee = 0.0;
        transaction.totalAmount = 100.0;
        transaction.currency = "USD";
        transaction.status = TransactionStatus.PENDING;
        transaction.createdAt = LocalDateTime.now();
        return transaction;
    }
}
