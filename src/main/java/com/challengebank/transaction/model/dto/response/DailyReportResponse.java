package com.challengebank.transaction.model.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class DailyReportResponse {

    public LocalDate startDate;
    public LocalDate endDate;
    public List<DailyEntry> dailyData;

    public static class DailyEntry {
        public LocalDate date;
        public long transactionCount;
        public double totalAmount;
        public double totalFees;
        public Map<String, Long> byType;
    }
}
