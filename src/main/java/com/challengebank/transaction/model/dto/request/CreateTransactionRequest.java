package com.challengebank.transaction.model.dto.request;

import com.challengebank.transaction.model.enums.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public class CreateTransactionRequest {

    @NotNull(message = "Transaction type is required")
    public TransactionType transactionType;

    @Pattern(regexp = "^[0-9]{10,20}$", message = "Invalid account number format")
    public String sourceAccountNumber;

    @Pattern(regexp = "^[0-9]{10,20}$", message = "Invalid account number format")
    public String destinationAccountNumber;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    public Double amount;

    public String currency = "USD";

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    public String description;

    @Size(max = 100, message = "Reference number cannot exceed 100 characters")
    public String referenceNumber;

    public Map<String, Object> metadata;
}
