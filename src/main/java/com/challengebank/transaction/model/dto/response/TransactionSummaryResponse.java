package com.challengebank.transaction.model.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

public class TransactionSummaryResponse {

    public LocalDateTime startDate;
    public LocalDateTime endDate;
    public long totalTransactions;
    public double totalAmount;
    public double totalFees;
    public Map<String, TypeSummary> byType;
    public Map<String, Long> byStatus;
}
