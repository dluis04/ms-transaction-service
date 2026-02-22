package com.challengebank.transaction.service;

import com.challengebank.transaction.model.dto.response.DailyReportResponse;
import com.challengebank.transaction.model.dto.response.TransactionSummaryResponse;
import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    TransactionRepository transactionRepository;

    @InjectMocks
    ReportService reportService;

    @Test
    void testGetSummary_noAccountFilter() {
        LocalDateTime start = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2024, 1, 31, 23, 59);

        List<Transaction> transactions = List.of(
                createTransaction(TransactionType.TRANSFER, TransactionStatus.COMPLETED, 1000.0, 2.5),
                createTransaction(TransactionType.DEPOSIT, TransactionStatus.COMPLETED, 500.0, 0.0),
                createTransaction(TransactionType.WITHDRAWAL, TransactionStatus.FAILED, 200.0, 0.0)
        );

        when(transactionRepository.findByDateRangeList(start, end)).thenReturn(transactions);

        TransactionSummaryResponse response = reportService.getSummary(null, null, start, end);

        assertEquals(start, response.startDate);
        assertEquals(end, response.endDate);
        assertEquals(3, response.totalTransactions);
        assertEquals(1700.0, response.totalAmount);
        assertEquals(2.5, response.totalFees);
        assertNotNull(response.byType);
        assertNotNull(response.byStatus);
        assertTrue(response.byType.containsKey("TRANSFER"));
        assertTrue(response.byType.containsKey("DEPOSIT"));
        assertTrue(response.byType.containsKey("WITHDRAWAL"));
    }

    @Test
    void testGetSummary_withAccountFilter() {
        String accountNumber = "1234567890";
        LocalDateTime start = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2024, 1, 31, 23, 59);

        List<Transaction> transactions = List.of(
                createTransaction(TransactionType.TRANSFER, TransactionStatus.COMPLETED, 1000.0, 2.5)
        );

        when(transactionRepository.findByAccountNumberAndDateRangeList(accountNumber, start, end))
                .thenReturn(transactions);

        TransactionSummaryResponse response = reportService.getSummary(accountNumber, null, start, end);

        assertEquals(1, response.totalTransactions);
        verify(transactionRepository).findByAccountNumberAndDateRangeList(accountNumber, start, end);
    }

    @Test
    void testGetSummary_withBlankAccountFilter() {
        LocalDateTime start = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2024, 1, 31, 23, 59);

        when(transactionRepository.findByDateRangeList(start, end)).thenReturn(List.of());

        reportService.getSummary("  ", null, start, end);

        verify(transactionRepository).findByDateRangeList(start, end);
    }

    @Test
    void testGetSummary_invalidDateRange() {
        LocalDateTime start = LocalDateTime.of(2024, 1, 31, 0, 0);
        LocalDateTime end = LocalDateTime.of(2024, 1, 1, 0, 0);

        assertThrows(IllegalArgumentException.class,
                () -> reportService.getSummary(null, null, start, end));
    }

    @Test
    void testGetSummary_emptyTransactions() {
        LocalDateTime start = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2024, 1, 31, 23, 59);

        when(transactionRepository.findByDateRangeList(start, end)).thenReturn(List.of());

        TransactionSummaryResponse response = reportService.getSummary(null, null, start, end);

        assertEquals(0, response.totalTransactions);
        assertEquals(0.0, response.totalAmount);
        assertEquals(0.0, response.totalFees);
        assertTrue(response.byType.isEmpty());
        assertTrue(response.byStatus.isEmpty());
    }

    @Test
    void testGetSummary_statusBreakdown() {
        LocalDateTime start = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2024, 1, 31, 23, 59);

        List<Transaction> transactions = List.of(
                createTransaction(TransactionType.TRANSFER, TransactionStatus.COMPLETED, 1000.0, 0.0),
                createTransaction(TransactionType.TRANSFER, TransactionStatus.COMPLETED, 500.0, 0.0),
                createTransaction(TransactionType.DEPOSIT, TransactionStatus.FAILED, 200.0, 0.0)
        );

        when(transactionRepository.findByDateRangeList(start, end)).thenReturn(transactions);

        TransactionSummaryResponse response = reportService.getSummary(null, null, start, end);

        assertEquals(2L, response.byStatus.get("COMPLETED"));
        assertEquals(1L, response.byStatus.get("FAILED"));
    }

    @Test
    void testGetDailyReport_success() {
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 3);

        Transaction tx1 = createTransaction(TransactionType.TRANSFER, TransactionStatus.COMPLETED, 1000.0, 2.5);
        tx1.createdAt = LocalDateTime.of(2024, 1, 1, 10, 0);

        Transaction tx2 = createTransaction(TransactionType.DEPOSIT, TransactionStatus.COMPLETED, 500.0, 0.0);
        tx2.createdAt = LocalDateTime.of(2024, 1, 2, 14, 0);

        when(transactionRepository.findByDateRangeList(any(), any())).thenReturn(List.of(tx1, tx2));

        DailyReportResponse response = reportService.getDailyReport(startDate, endDate, null);

        assertEquals(startDate, response.startDate);
        assertEquals(endDate, response.endDate);
        assertEquals(3, response.dailyData.size()); // 3 days: Jan 1, 2, 3
    }

    @Test
    void testGetDailyReport_withAccountFilter() {
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 1);
        String accountNumber = "1234567890";

        when(transactionRepository.findByAccountNumberAndDateRangeList(
                eq(accountNumber), any(), any())).thenReturn(List.of());

        DailyReportResponse response = reportService.getDailyReport(startDate, endDate, accountNumber);

        assertEquals(1, response.dailyData.size());
        verify(transactionRepository).findByAccountNumberAndDateRangeList(eq(accountNumber), any(), any());
    }

    @Test
    void testGetDailyReport_withBlankAccountFilter() {
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 1);

        when(transactionRepository.findByDateRangeList(any(), any())).thenReturn(List.of());

        reportService.getDailyReport(startDate, endDate, "  ");

        verify(transactionRepository).findByDateRangeList(any(), any());
    }

    @Test
    void testGetDailyReport_invalidDateRange() {
        LocalDate startDate = LocalDate.of(2024, 1, 31);
        LocalDate endDate = LocalDate.of(2024, 1, 1);

        assertThrows(IllegalArgumentException.class,
                () -> reportService.getDailyReport(startDate, endDate, null));
    }

    @Test
    void testGetDailyReport_entryBreakdown() {
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 1);

        Transaction tx1 = createTransaction(TransactionType.TRANSFER, TransactionStatus.COMPLETED, 1000.0, 2.5);
        tx1.createdAt = LocalDateTime.of(2024, 1, 1, 10, 0);

        Transaction tx2 = createTransaction(TransactionType.DEPOSIT, TransactionStatus.COMPLETED, 300.0, 0.0);
        tx2.createdAt = LocalDateTime.of(2024, 1, 1, 15, 0);

        when(transactionRepository.findByDateRangeList(any(), any())).thenReturn(List.of(tx1, tx2));

        DailyReportResponse response = reportService.getDailyReport(startDate, endDate, null);

        assertEquals(1, response.dailyData.size());
        DailyReportResponse.DailyEntry entry = response.dailyData.get(0);
        assertEquals(2, entry.transactionCount);
        assertEquals(1300.0, entry.totalAmount);
        assertEquals(2.5, entry.totalFees);
        assertTrue(entry.byType.containsKey("TRANSFER"));
        assertTrue(entry.byType.containsKey("DEPOSIT"));
    }

    private Transaction createTransaction(TransactionType type, TransactionStatus status,
                                           double amount, double fee) {
        Transaction t = new Transaction();
        t.transactionId = UUID.randomUUID();
        t.transactionType = type;
        t.status = status;
        t.amount = amount;
        t.fee = fee;
        t.totalAmount = amount + fee;
        t.currency = "USD";
        t.createdAt = LocalDateTime.now();
        return t;
    }
}
