package com.challengebank.transaction.service;

import com.challengebank.transaction.model.dto.response.DailyReportResponse;
import com.challengebank.transaction.model.dto.response.TransactionSummaryResponse;
import com.challengebank.transaction.model.dto.response.TypeSummary;
import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.repository.TransactionRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class ReportService {

    @Inject
    TransactionRepository transactionRepository;

    public TransactionSummaryResponse getSummary(String accountNumber, String customerId,
                                                  LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before end date");
        }

        List<Transaction> transactions;
        if (accountNumber != null && !accountNumber.isBlank()) {
            transactions = transactionRepository.findByAccountNumberAndDateRangeList(
                    accountNumber, startDate, endDate);
        } else {
            transactions = transactionRepository.findByDateRangeList(startDate, endDate);
        }

        TransactionSummaryResponse response = new TransactionSummaryResponse();
        response.startDate = startDate;
        response.endDate = endDate;
        response.totalTransactions = transactions.size();
        response.totalAmount = transactions.stream().mapToDouble(t -> t.amount).sum();
        response.totalFees = transactions.stream().mapToDouble(t -> t.fee).sum();

        response.byType = buildTypeSummary(transactions);
        response.byStatus = buildStatusSummary(transactions);
        return response;
    }

    public DailyReportResponse getDailyReport(LocalDate startDate, LocalDate endDate, String accountNumber) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before end date");
        }

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59);

        List<Transaction> transactions;
        if (accountNumber != null && !accountNumber.isBlank()) {
            transactions = transactionRepository.findByAccountNumberAndDateRangeList(
                    accountNumber, startDateTime, endDateTime);
        } else {
            transactions = transactionRepository.findByDateRangeList(startDateTime, endDateTime);
        }

        Map<LocalDate, List<Transaction>> byDate = transactions.stream()
                .collect(Collectors.groupingBy(t -> t.createdAt.toLocalDate()));

        List<DailyReportResponse.DailyEntry> dailyData = new ArrayList<>();
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            List<Transaction> dayTransactions = byDate.getOrDefault(current, List.of());
            DailyReportResponse.DailyEntry entry = new DailyReportResponse.DailyEntry();
            entry.date = current;
            entry.transactionCount = dayTransactions.size();
            entry.totalAmount = dayTransactions.stream().mapToDouble(t -> t.amount).sum();
            entry.totalFees = dayTransactions.stream().mapToDouble(t -> t.fee).sum();
            entry.byType = buildTypeCountMap(dayTransactions);
            dailyData.add(entry);
            current = current.plusDays(1);
        }

        DailyReportResponse response = new DailyReportResponse();
        response.startDate = startDate;
        response.endDate = endDate;
        response.dailyData = dailyData;
        return response;
    }

    private Map<String, TypeSummary> buildTypeSummary(List<Transaction> transactions) {
        Map<String, TypeSummary> byType = new HashMap<>();
        for (TransactionType type : TransactionType.values()) {
            List<Transaction> typed = transactions.stream()
                    .filter(t -> t.transactionType == type)
                    .toList();
            if (!typed.isEmpty()) {
                TypeSummary summary = new TypeSummary();
                summary.count = typed.size();
                summary.totalAmount = typed.stream().mapToDouble(t -> t.amount).sum();
                summary.averageAmount = typed.stream().mapToDouble(t -> t.amount).average().orElse(0.0);
                summary.totalFees = typed.stream().mapToDouble(t -> t.fee).sum();
                byType.put(type.name(), summary);
            }
        }
        return byType;
    }

    private Map<String, Long> buildStatusSummary(List<Transaction> transactions) {
        Map<String, Long> byStatus = new HashMap<>();
        for (TransactionStatus status : TransactionStatus.values()) {
            long count = transactions.stream().filter(t -> t.status == status).count();
            if (count > 0) {
                byStatus.put(status.name(), count);
            }
        }
        return byStatus;
    }

    private Map<String, Long> buildTypeCountMap(List<Transaction> transactions) {
        Map<String, Long> typeCount = new HashMap<>();
        for (TransactionType type : TransactionType.values()) {
            long count = transactions.stream().filter(t -> t.transactionType == type).count();
            if (count > 0) {
                typeCount.put(type.name(), count);
            }
        }
        return typeCount;
    }
}
