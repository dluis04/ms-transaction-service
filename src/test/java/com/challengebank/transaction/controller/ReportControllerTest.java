package com.challengebank.transaction.controller;

import com.challengebank.transaction.model.dto.response.DailyReportResponse;
import com.challengebank.transaction.model.dto.response.TransactionSummaryResponse;
import com.challengebank.transaction.service.ReportService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    @Mock
    ReportService reportService;

    @InjectMocks
    ReportController controller;

    @Test
    void testGetTransactionSummary_success() {
        TransactionSummaryResponse expected = new TransactionSummaryResponse();

        when(reportService.getSummary(isNull(), isNull(), any(), any())).thenReturn(expected);

        Response response = controller.getTransactionSummary(
                null, null, "2024-01-01T00:00:00", "2024-01-31T23:59:59");

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testGetTransactionSummary_withAccountFilter() {
        TransactionSummaryResponse expected = new TransactionSummaryResponse();

        when(reportService.getSummary(eq("1234567890"), isNull(), any(), any())).thenReturn(expected);

        Response response = controller.getTransactionSummary(
                "1234567890", null, "2024-01-01T00:00:00", "2024-01-31T23:59:59");

        assertEquals(200, response.getStatus());
    }

    @Test
    void testGetTransactionSummary_missingStartDate() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.getTransactionSummary(null, null, null, "2024-01-31T23:59:59"));
    }

    @Test
    void testGetTransactionSummary_missingEndDate() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.getTransactionSummary(null, null, "2024-01-01T00:00:00", null));
    }

    @Test
    void testGetDailyReport_success() {
        DailyReportResponse expected = new DailyReportResponse();

        when(reportService.getDailyReport(any(), any(), isNull())).thenReturn(expected);

        Response response = controller.getDailyReport("2024-01-01", "2024-01-31", null);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testGetDailyReport_withAccountFilter() {
        DailyReportResponse expected = new DailyReportResponse();

        when(reportService.getDailyReport(any(), any(), eq("1234567890"))).thenReturn(expected);

        Response response = controller.getDailyReport("2024-01-01", "2024-01-31", "1234567890");

        assertEquals(200, response.getStatus());
    }

    @Test
    void testGetDailyReport_missingStartDate() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.getDailyReport(null, "2024-01-31", null));
    }

    @Test
    void testGetDailyReport_missingEndDate() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.getDailyReport("2024-01-01", null, null));
    }
}
